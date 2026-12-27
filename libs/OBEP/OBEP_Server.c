#define _POSIX_C_SOURCE 200809L
#include "OBEP.h"

#include <mysql.h>
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <limits.h>

int clients[NB_MAX_CLIENTS];
int nbClients = 0;
pthread_mutex_t mutexClients = PTHREAD_MUTEX_INITIALIZER;

MYSQL *connexionBD = NULL;
pthread_mutex_t mutexBD = PTHREAD_MUTEX_INITIALIZER;

bool estConnecte(int socket)
{
    bool trouve = false;
    pthread_mutex_lock(&mutexClients);
    for (int i = 0; i < nbClients; ++i)
        if (clients[i] == socket) { trouve = true; break; }
    pthread_mutex_unlock(&mutexClients);
    return trouve;
}

bool ajoutConnexion(int socket)
{
    bool ok = false;
    pthread_mutex_lock(&mutexClients);
    if (nbClients < NB_MAX_CLIENTS) {
        clients[nbClients++] = socket;
        ok = true;
    }
    pthread_mutex_unlock(&mutexClients);
    return ok;
}

void OBEP_LOGOUT(int socket)
{
    pthread_mutex_lock(&mutexClients);
    for (int i = 0; i < nbClients; ++i) {
        if (clients[i] == socket) {
            for (int j = i; j < nbClients - 1; ++j)
                clients[j] = clients[j + 1];
            --nbClients;
            break;
        }
    }
    pthread_mutex_unlock(&mutexClients);
}

bool OBEP_INIT_DB(const char *host, const char *user,
                  const char *password, const char *database, int port)
{
    pthread_mutex_lock(&mutexBD);
    if (connexionBD) { pthread_mutex_unlock(&mutexBD); return true; }
    connexionBD = mysql_init(NULL);
    if (!connexionBD || !mysql_real_connect(connexionBD, host, user, password,
                                          database, port, NULL, 0)) {
        fprintf(stderr, "Impossible de se connecter a MySQL\n");
        if (connexionBD) { mysql_close(connexionBD); connexionBD = NULL; }
        pthread_mutex_unlock(&mutexBD);
        return false;
    }
    mysql_set_character_set(connexionBD, "utf8mb4");
    pthread_mutex_unlock(&mutexBD);
    return true;
}

void OBEP_CLOSE_BD(void)
{
    pthread_mutex_lock(&mutexBD);
    if (connexionBD) { mysql_close(connexionBD); connexionBD = NULL; }
    pthread_mutex_unlock(&mutexBD);
}

char *echapperSQL(const char *texte)
{
    if (!texte) return NULL;
    size_t n = strlen(texte);
    if (n > OBEP_MAX_MESSAGE) return NULL;
    char *resultat = malloc(2 * n + 1);
    if (resultat) mysql_real_escape_string(connexionBD, resultat, texte, (unsigned long)n);
    return resultat;
}

bool OBEP_LOGIN(const char *user, const char *password)
{
    bool ok = false;
    pthread_mutex_lock(&mutexBD);
    if (!connexionBD) goto fin;
    char *u = echapperSQL(user);
    char *p = echapperSQL(password);
    if (!u || !p) { free(u); free(p); goto fin; }
    char sql[1024];
    int n = snprintf(sql, sizeof(sql),
                     "SELECT id FROM employees WHERE login='%s' AND password='%s'",
                     u, p);
    free(u); free(p);
    if (n < 0 || (size_t)n >= sizeof(sql) || mysql_query(connexionBD, sql) != 0)
        goto fin;
    MYSQL_RES *res = mysql_store_result(connexionBD);
    if (res) { ok = mysql_num_rows(res) > 0; mysql_free_result(res); }
fin:
    pthread_mutex_unlock(&mutexBD);
    return ok;
}

Author *OBEP_GET_AUTHORS(int *count)
{
    if (!count) return NULL;
    *count = -1;
    pthread_mutex_lock(&mutexBD);
    if (!connexionBD || mysql_query(connexionBD,
        "SELECT id, last_name, first_name FROM authors ORDER BY id") != 0)
        goto erreur;
    MYSQL_RES *res = mysql_store_result(connexionBD);
    if (!res) goto erreur;
    my_ulonglong n = mysql_num_rows(res);
    if (n > INT_MAX) { mysql_free_result(res); goto erreur; }
    if (n == 0) { *count = 0; mysql_free_result(res); goto erreur; }
    Author *a = calloc((size_t)n, sizeof(Author));
    if (!a) { mysql_free_result(res); goto erreur; }
    MYSQL_ROW row;
    int i = 0;
    while ((row = mysql_fetch_row(res)) != NULL) {
        a[i].id = atoi(row[0]);
        snprintf(a[i].lastName, sizeof(a[i].lastName), "%s", row[1] ? row[1] : "");
        snprintf(a[i].firstName, sizeof(a[i].firstName), "%s", row[2] ? row[2] : "");
        ++i;
    }
    *count = i;
    mysql_free_result(res);
    pthread_mutex_unlock(&mutexBD);
    return a;
erreur:
    pthread_mutex_unlock(&mutexBD);
    return NULL;
}

Subject *OBEP_GET_SUBJECTS(int *count)
{
    if (!count) return NULL;
    *count = -1;
    pthread_mutex_lock(&mutexBD);
    if (!connexionBD || mysql_query(connexionBD,
        "SELECT id, name FROM subjects ORDER BY id") != 0)
        goto erreur;
    MYSQL_RES *res = mysql_store_result(connexionBD);
    if (!res) goto erreur;
    my_ulonglong n = mysql_num_rows(res);
    if (n > INT_MAX) { mysql_free_result(res); goto erreur; }
    if (n == 0) { *count = 0; mysql_free_result(res); goto erreur; }
    Subject *s = calloc((size_t)n, sizeof(Subject));
    if (!s) { mysql_free_result(res); goto erreur; }
    MYSQL_ROW row;
    int i = 0;
    while ((row = mysql_fetch_row(res)) != NULL) {
        s[i].id = atoi(row[0]);
        snprintf(s[i].name, sizeof(s[i].name), "%s", row[1] ? row[1] : "");
        ++i;
    }
    *count = i;
    mysql_free_result(res);
    pthread_mutex_unlock(&mutexBD);
    return s;
erreur:
    pthread_mutex_unlock(&mutexBD);
    return NULL;
}

bool queryExiste(const char *sql)
{
    if (mysql_query(connexionBD, sql) != 0) return false;
    MYSQL_RES *res = mysql_store_result(connexionBD);
    if (!res) return false;
    bool existe = mysql_num_rows(res) > 0;
    mysql_free_result(res);
    return existe;
}

int OBEP_ADD_AUTHOR(const char *lastName, const char *firstName, const char *birthDate)
{
    int id = -1;
    pthread_mutex_lock(&mutexBD);
    if (!connexionBD) goto fin;
    char *last = echapperSQL(lastName);
    char *first = echapperSQL(firstName);
    char *birth = echapperSQL(birthDate);
    if (!last || !first || !birth) { free(last); free(first); free(birth); goto fin; }
    char sql[2048];
    int n = snprintf(sql, sizeof(sql),
        "SELECT id FROM authors WHERE last_name='%s' AND first_name='%s' AND birth_date='%s'",
        last, first, birth);
    if (n < 0 || (size_t)n >= sizeof(sql)) goto liberer;
    if (mysql_query(connexionBD, sql) != 0) goto liberer;
    MYSQL_RES *res = mysql_store_result(connexionBD);
    if (!res) goto liberer;
    bool existe = mysql_num_rows(res) > 0;
    mysql_free_result(res);
    if (existe) goto liberer;
    n = snprintf(sql, sizeof(sql),
        "INSERT INTO authors (last_name, first_name, birth_date) VALUES ('%s','%s','%s')",
        last, first, birth);
    if (n >= 0 && (size_t)n < sizeof(sql) && mysql_query(connexionBD, sql) == 0)
        id = (int)mysql_insert_id(connexionBD);
liberer:
    free(last); free(first); free(birth);
fin:
    pthread_mutex_unlock(&mutexBD);
    return id;
}

int OBEP_ADD_SUBJECT(const char *name)
{
    int id = -1;
    pthread_mutex_lock(&mutexBD);
    if (!connexionBD) goto fin;
    char *nom = echapperSQL(name);
    if (!nom) goto fin;
    char sql[1024];
    int n = snprintf(sql, sizeof(sql), "SELECT id FROM subjects WHERE name='%s'", nom);
    if (n < 0 || (size_t)n >= sizeof(sql) || mysql_query(connexionBD, sql) != 0)
        goto liberer;
    MYSQL_RES *res = mysql_store_result(connexionBD);
    if (!res) goto liberer;
    bool existe = mysql_num_rows(res) > 0;
    mysql_free_result(res);
    if (existe) goto liberer;
    n = snprintf(sql, sizeof(sql), "INSERT INTO subjects (name) VALUES ('%s')", nom);
    if (n >= 0 && (size_t)n < sizeof(sql) && mysql_query(connexionBD, sql) == 0)
        id = (int)mysql_insert_id(connexionBD);
liberer:
    free(nom);
fin:
    pthread_mutex_unlock(&mutexBD);
    return id;
}

int OBEP_ADD_BOOK(int authorId, int subjectId, const char *title,
                  const char *isbn, int pageCount, int stockQuantity,
                  float price, int publishYear)
{
    if (authorId <= 0 || subjectId <= 0 || pageCount <= 0 || stockQuantity < 0 || price < 0)
        return -1;
    int id = -1;
    pthread_mutex_lock(&mutexBD);
    if (!connexionBD) goto fin;
    char sql[2048];
    snprintf(sql, sizeof(sql), "SELECT id FROM authors WHERE id=%d", authorId);
    if (!queryExiste(sql)) goto fin;
    snprintf(sql, sizeof(sql), "SELECT id FROM subjects WHERE id=%d", subjectId);
    if (!queryExiste(sql)) goto fin;
    char *titre = echapperSQL(title);
    char *isbnSQL = echapperSQL(isbn);
    if (!titre || !isbnSQL) { free(titre); free(isbnSQL); goto fin; }
    int n = snprintf(sql, sizeof(sql),
        "INSERT INTO books (author_id, subject_id, title, isbn, page_count, "
        "stock_quantity, price, publish_year) "
        "VALUES (%d,%d,'%s','%s',%d,%d,%.2f,%d)",
        authorId, subjectId, titre, isbnSQL,
        pageCount, stockQuantity, (double)price, publishYear);
    free(titre); free(isbnSQL);
    if (n >= 0 && (size_t)n < sizeof(sql) && mysql_query(connexionBD, sql) == 0)
        id = (int)mysql_insert_id(connexionBD);
fin:
    pthread_mutex_unlock(&mutexBD);
    return id;
}

bool ajouterChamp(char *reponse, size_t capacity, const char *champ)
{
    char escaped[OBEP_MAX_MESSAGE];
    if (!OBEP_Escape(champ, escaped, sizeof escaped)) return false;
    size_t len = strlen(reponse);
    int n = snprintf(reponse + len, capacity - len, "%s#", escaped);
    return n >= 0 && (size_t)n < capacity - len;
}

bool erreur(char *reponse, size_t capacity, const char *cmd, const char *motif)
{
    int n = snprintf(reponse, capacity, "%s#ko#", cmd);
    if (n < 0 || (size_t)n >= capacity) return false;
    return ajouterChamp(reponse, capacity, motif);
}

bool ok(char *reponse, size_t capacity, const char *cmd)
{
    int n = snprintf(reponse, capacity, "%s#ok#", cmd);
    return n >= 0 && (size_t)n < capacity;
}

bool OBEP(char *requete, char *reponse, size_t reponseCapacity, int socket)
{
    if (!requete || !reponse || reponseCapacity == 0) return false;
    reponse[0] = '\0';
    char *save = NULL;
    char *cmd = strtok_r(requete, "#", &save);
    if (!cmd) { erreur(reponse, reponseCapacity, "UNKNOWN", "Requete vide"); return true; }

    if (strcmp(cmd, "LOGIN") == 0) {
        char *user = strtok_r(NULL, "#", &save);
        char *pass = strtok_r(NULL, "#", &save);
        if (!user || !pass || !OBEP_Unescape(user) || !OBEP_Unescape(pass)) {
            erreur(reponse, reponseCapacity, cmd, "Parametres invalides"); return true;
        }
        if (estConnecte(socket)) { erreur(reponse, reponseCapacity, cmd, "Deja connecte"); return true; }
        if (OBEP_LOGIN(user, pass) && ajoutConnexion(socket)) ok(reponse, reponseCapacity, cmd);
        else erreur(reponse, reponseCapacity, cmd, "Identifiants invalides ou serveur plein");
        return true;
    }

    if (strcmp(cmd, "LOGOUT") == 0) {
        OBEP_LOGOUT(socket);
        ok(reponse, reponseCapacity, cmd);
        return false;
    }

    if (!estConnecte(socket)) {
        erreur(reponse, reponseCapacity, cmd, "Non connecte");
        return true;
    }

    if (strcmp(cmd, "GET_AUTHORS") == 0) {
        int count;
        Author *a = OBEP_GET_AUTHORS(&count);
        if (count < 0) { erreur(reponse, reponseCapacity, cmd, "Erreur BD"); return true; }
        ok(reponse, reponseCapacity, cmd);
        char champ[64];
        snprintf(champ, sizeof champ, "%d", count);
        bool possible = ajouterChamp(reponse, reponseCapacity, champ);
        for (int i = 0; possible && i < count; ++i) {
            snprintf(champ, sizeof champ, "%d", a[i].id);
            possible = ajouterChamp(reponse, reponseCapacity, champ) &&
                       ajouterChamp(reponse, reponseCapacity, a[i].lastName) &&
                       ajouterChamp(reponse, reponseCapacity, a[i].firstName);
        }
        free(a);
        if (!possible) erreur(reponse, reponseCapacity, cmd, "Liste trop longue");
        return true;
    }

    if (strcmp(cmd, "GET_SUBJECTS") == 0) {
        int count;
        Subject *s = OBEP_GET_SUBJECTS(&count);
        if (count < 0) { erreur(reponse, reponseCapacity, cmd, "Erreur BD"); return true; }
        ok(reponse, reponseCapacity, cmd);
        char champ[64];
        snprintf(champ, sizeof champ, "%d", count);
        bool possible = ajouterChamp(reponse, reponseCapacity, champ);
        for (int i = 0; possible && i < count; ++i) {
            snprintf(champ, sizeof champ, "%d", s[i].id);
            possible = ajouterChamp(reponse, reponseCapacity, champ) &&
                       ajouterChamp(reponse, reponseCapacity, s[i].name);
        }
        free(s);
        if (!possible) erreur(reponse, reponseCapacity, cmd, "Liste trop longue");
        return true;
    }

    if (strcmp(cmd, "ADD_AUTHOR") == 0) {
        char *last = strtok_r(NULL, "#", &save);
        char *first = strtok_r(NULL, "#", &save);
        char *birth = strtok_r(NULL, "#", &save);
        if (!last || !first || !birth || !OBEP_Unescape(last) ||
            !OBEP_Unescape(first) || !OBEP_Unescape(birth)) {
            erreur(reponse, reponseCapacity, cmd, "Parametres invalides"); return true;
        }
        int id = OBEP_ADD_AUTHOR(last, first, birth);
        ok(reponse, reponseCapacity, cmd);
        char champ[32]; snprintf(champ, sizeof champ, "%d", id);
        if (!ajouterChamp(reponse, reponseCapacity, champ))
            erreur(reponse, reponseCapacity, cmd, "Reponse trop longue");
        return true;
    }

    if (strcmp(cmd, "ADD_SUBJECT") == 0) {
        char *name = strtok_r(NULL, "#", &save);
        if (!name || !OBEP_Unescape(name)) {
            erreur(reponse, reponseCapacity, cmd, "Parametre invalide"); return true;
        }
        int id = OBEP_ADD_SUBJECT(name);
        ok(reponse, reponseCapacity, cmd);
        char champ[32]; snprintf(champ, sizeof champ, "%d", id);
        if (!ajouterChamp(reponse, reponseCapacity, champ))
            erreur(reponse, reponseCapacity, cmd, "Reponse trop longue");
        return true;
    }

    if (strcmp(cmd, "ADD_BOOK") == 0) {
        char *fields[8];
        for (int i = 0; i < 8; ++i) {
            fields[i] = strtok_r(NULL, "#", &save);
            if (!fields[i] || !OBEP_Unescape(fields[i])) {
                erreur(reponse, reponseCapacity, cmd, "Parametres invalides"); return true;
            }
        }
        int id = OBEP_ADD_BOOK(atoi(fields[0]), atoi(fields[1]), fields[2],
                               fields[3], atoi(fields[4]), atoi(fields[5]),
                               (float)atof(fields[6]), atoi(fields[7]));
        ok(reponse, reponseCapacity, cmd);
        char champ[32]; snprintf(champ, sizeof champ, "%d", id);
        if (!ajouterChamp(reponse, reponseCapacity, champ))
            erreur(reponse, reponseCapacity, cmd, "Reponse trop longue");
        return true;
    }

    erreur(reponse, reponseCapacity, cmd, "Commande inconnue");
    return true;
}
