#define _POSIX_C_SOURCE 200112L

#include <stdio.h>
#include <stdlib.h>
#include <unistd.h>
#include <string.h>
#include <signal.h>
#include <pthread.h>

#include "../libs/TCP/TCP.h"
#include "../libs/OBEP/OBEP.h"

#define TAILLE_FILE_ATTENTE 20

void HandlerSIGINT(int s);
void TraitementConnexion(int sService);
void *FctThreadClient(void *p);
int loadConfig(int *nbThreadsPool, int *port);

volatile sig_atomic_t sEcoute = -1;
volatile sig_atomic_t arretDemande = 0;

int socketsAcceptees[TAILLE_FILE_ATTENTE];
int indiceEcriture = 0, indiceLecture = 0;
int nbSocketsEnAttente = 0;
pthread_mutex_t mutexSocketsAcceptees = PTHREAD_MUTEX_INITIALIZER;
pthread_cond_t condSocketsAcceptees = PTHREAD_COND_INITIALIZER;

int main(void)
{
    int nbThreadsPool, port;

    if (loadConfig(&nbThreadsPool, &port) == -1) {
        fprintf(stderr, "Erreur lors du chargement de la configuration\n");
        return 1;
    }

    printf("Configuration : %d threads, port %d\n", nbThreadsPool, port);

    if (!OBEP_INIT_DB("docker0.azernet.xyz", "root", "ppbM7rg0yDLd9HlFRnYo62hDMWkkR6cw", "books", 3319)) {
        fprintf(stderr, "Erreur de connexion a MySQL\n");
        return 1;
    }

    sEcoute = ServerSocket(port);
    if (sEcoute < 3) {
        fprintf(stderr, "Erreur de ServerSocket\n");
        OBEP_CLOSE_BD();
        return 1;
    }

    struct sigaction A = {0};
    A.sa_handler = HandlerSIGINT;
    sigemptyset(&A.sa_mask);
    A.sa_flags = 0;
    if (sigaction(SIGINT, &A, NULL) == -1) {
        perror("sigaction");
        close((int)sEcoute);
        OBEP_CLOSE_BD();
        return 1;
    }

    signal(SIGPIPE, SIG_IGN);

    sigset_t masque;
    sigemptyset(&masque);
    sigaddset(&masque, SIGINT);
    pthread_sigmask(SIG_BLOCK, &masque, NULL);

    printf("Creation du pool de threads.\n");
    pthread_t th;
    for (int i = 0; i < nbThreadsPool; i++) {
        int err = pthread_create(&th, NULL, FctThreadClient, NULL);
        if (err != 0) {
            fprintf(stderr, "Erreur pthread_create : %s\n", strerror(err));
            close((int)sEcoute);
            OBEP_CLOSE_BD();

            return 1;
        }
        pthread_detach(th);
    }

    pthread_sigmask(SIG_UNBLOCK, &masque, NULL);

    printf("Demarrage du serveur.\n");
    while (!arretDemande) {
        char ipClient[IPV4_STRING_SIZE];
        printf("Attente d'une connexion...\n");
        int sService = Accept((int)sEcoute, ipClient);

        if (sService == -1) {
            if (!arretDemande)
                perror("Erreur de Accept");
            break;
        }

        if (arretDemande) {
            close(sService);
            break;
        }

        printf("Connexion acceptee : IP=%s socket=%d\n", ipClient, sService);

        pthread_mutex_lock(&mutexSocketsAcceptees);
        if (nbSocketsEnAttente == TAILLE_FILE_ATTENTE) {
            pthread_mutex_unlock(&mutexSocketsAcceptees);
            printf("File pleine : connexion refusee\n");
            close(sService);
            continue;
        }

        socketsAcceptees[indiceEcriture] = sService;
        indiceEcriture = (indiceEcriture + 1) % TAILLE_FILE_ATTENTE;
        nbSocketsEnAttente++;
        pthread_cond_signal(&condSocketsAcceptees);
        pthread_mutex_unlock(&mutexSocketsAcceptees);
    }

    if (!arretDemande)
        close((int)sEcoute);
    printf("Arret du serveur.\n");
    return 0;
}

void *FctThreadClient(void *p)
{
    (void)p;

    while (1) {
        pthread_mutex_lock(&mutexSocketsAcceptees);
        while (nbSocketsEnAttente == 0)
            pthread_cond_wait(&condSocketsAcceptees, &mutexSocketsAcceptees);

        int sService = socketsAcceptees[indiceLecture];
        indiceLecture = (indiceLecture + 1) % TAILLE_FILE_ATTENTE;
        nbSocketsEnAttente--;
        pthread_mutex_unlock(&mutexSocketsAcceptees);

        printf("\t[THREAD %lu] Socket %d\n",
               (unsigned long)pthread_self(), sService);
        TraitementConnexion(sService);

        OBEP_LOGOUT(sService);
        close(sService);
    }
    return NULL;
}

void TraitementConnexion(int sService)
{
    char requete[TAILLE_MAX_DATA + 1];
    char reponse[OBEP_MAX_MESSAGE + 1];
    bool onContinue = true;

    while (onContinue) {
        int nbLus = Receive(sService, requete);
        if (nbLus <= 0) {
            printf("\tFin de connexion socket %d (Receive=%d)\n", sService, nbLus);
            break;
        }

        requete[nbLus] = '\0';
        printf("\tRequête complète (%d octets) : %s\n", nbLus, requete);

        onContinue = OBEP(requete, reponse, sizeof(reponse), sService);

        if (reponse[0] == '\0') {
            fprintf(stderr, "Reponse OBEP vide\n");
            break;
        }

        printf("\tRéponse complète : %s\n", reponse);

        if (Send(sService, reponse, (int)strlen(reponse)) < 0) {
            perror("Erreur de Send");
            break;
        }
    }
}

void HandlerSIGINT(int s)
{
    (void)s;
    arretDemande = 1;
    if (sEcoute >= 0)
        close((int)sEcoute);
}

int loadConfig(int *nbThreadsPool, int *port)
{
    FILE *conFile = fopen("./server.conf", "r");
    if (conFile == NULL) {
        perror("Impossible d'ouvrir server.conf");
        return -1;
    }

    char line[256];
    *nbThreadsPool = 0;
    *port = 0;

    while (fgets(line, sizeof(line), conFile) != NULL) {
        char *key = strtok(line, "=\r\n ");
        char *value = strtok(NULL, "=\r\n ");

        if (key == NULL || key[0] == '#')
            continue;
        if (value == NULL) {
            fprintf(stderr, "Valeur manquante pour %s\n", key);
            fclose(conFile);
            return -1;
        }

        if (strcmp(key, "NB_THREADS_POOL") == 0)
            *nbThreadsPool = atoi(value);
        else if (strcmp(key, "PORT") == 0)
            *port = atoi(value);
        else
            fprintf(stderr, "Parametre inconnu : %s\n", key);
    }

    fclose(conFile);
    if (*nbThreadsPool < 1 || *nbThreadsPool > NB_MAX_CLIENTS ||
        *port < 1 || *port > 65535) {
        fprintf(stderr, "Configuration invalide\n");
        return -1;
    }
    return 0;
}
