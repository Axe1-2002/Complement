#define _POSIX_C_SOURCE 200112L

#include "TCP.h"
#include <arpa/inet.h>
#include <errno.h>
#include <fcntl.h>
#include <netdb.h>
#include <sys/socket.h>
#include <string.h>
#include <stdlib.h>
#include <stdio.h>
#include <unistd.h>
#include <sys/select.h>

static int writeAll(int socket, const void *buffer, size_t size)
{
    const char *current = buffer;
    size_t written = 0;

    while (written < size)
    {
        ssize_t result = write(socket, current + written, size - written);
        if (result < 0 && errno == EINTR)
            continue;
        if (result <= 0)
            return -1;
        written += (size_t)result;
    }
    return 0;
}

static int readAll(int socket, void *buffer, size_t size)
{
    char *current = buffer;
    size_t received = 0;

    while (received < size)
    {
        ssize_t result = read(socket, current + received, size - received);
        if (result < 0 && errno == EINTR)
            continue;
        if (result <= 0)
            return -1;
        received += (size_t)result;
    }
    return 0;
}

int ServerSocket(int port){
    if (port==0)
    {
        return -1;
    }
    int sEcoute;
    if ((sEcoute = socket(AF_INET, SOCK_STREAM, 0)) == -1)
    {
        perror("Erreur de socket()");
        exit(1);
        }
    int reutiliserAdresse = 1;
    if (setsockopt(sEcoute, SOL_SOCKET, SO_REUSEADDR,
                   &reutiliserAdresse, sizeof(reutiliserAdresse)) == -1)
    {
        perror("Erreur de setsockopt(SO_REUSEADDR)");
        close(sEcoute);
        return -1;
    }
    struct addrinfo hints;
    struct addrinfo *result;
    memset(&hints, 0, sizeof(struct addrinfo));
    hints.ai_family = AF_INET;
    hints.ai_socktype = SOCK_STREAM;
    hints.ai_flags = AI_PASSIVE;
    char portString[6];
    snprintf(portString, sizeof(portString), "%d", port);
    if (getaddrinfo(NULL, portString, &hints, &result) != 0)
    {
        close(sEcoute);
        return -1;
    }
    if (bind(sEcoute, result->ai_addr, result->ai_addrlen) != 0)
    {
        perror("Erreur de bind");
        freeaddrinfo(result);
        close(sEcoute);
        return -1;
    }
    freeaddrinfo(result);
    if (listen(sEcoute,SOMAXCONN) == -1)
    {
        perror("Erreur de listen()");
        exit(1);
    }
    return sEcoute;

}
int Accept(int sEcoute, char *ipClient)
{
    if (sEcoute < 0)
    {
        return -1;
    }

    struct sockaddr_in clientAddress;
    socklen_t clientAddressLength = sizeof(clientAddress);
    int sService = accept(sEcoute,
                          (struct sockaddr *)&clientAddress,
                          &clientAddressLength);
    if (sService == -1)
    {
        perror("Erreur de accept()");
        return -1;
    }
    if (ipClient != NULL )
    {
        if (inet_ntop(AF_INET, &clientAddress.sin_addr, ipClient, INET_ADDRSTRLEN) == NULL)
        {
            perror("Erreur de inet_ntop()");
            return -1;
        }
    }

    return sService;
}

int ClientSocket(char* ipServeur,int portServeur){
    return ClientSocketTimeout(ipServeur, portServeur, 10000);
}

int ClientSocketTimeout(char* ipServeur,int portServeur,int timeoutMs){
    if (ipServeur == NULL || portServeur <= 0 || timeoutMs <= 0)
    {
        return -1;
    }
    int sClient;
    if ((sClient = socket(AF_INET, SOCK_STREAM, 0)) == -1)
        return -1;
    struct addrinfo hints;
    struct addrinfo *results;
    memset(&hints,0,sizeof(struct addrinfo));
    hints.ai_family = AF_INET;
    hints.ai_socktype = SOCK_STREAM;
    hints.ai_flags = AI_NUMERICSERV;
    char portString[6];
    snprintf(portString, sizeof(portString), "%d", portServeur);
    if (getaddrinfo(ipServeur, portString, &hints, &results) != 0)
    {
        close(sClient);
        return -1;
    }
    int flags = fcntl(sClient, F_GETFL, 0);
    if (flags < 0 || fcntl(sClient, F_SETFL, flags | O_NONBLOCK) < 0) {
        close(sClient);
        freeaddrinfo(results);
        return -1;
    }

    int connectResult = connect(sClient,results->ai_addr,results->ai_addrlen);
    if (connectResult < 0 && errno != EINPROGRESS) {
        close(sClient);
        freeaddrinfo(results);
        return -1;
    }
    if (connectResult < 0) {
        fd_set writable;
        FD_ZERO(&writable);
        FD_SET(sClient, &writable);
        struct timeval timeout = {
            .tv_sec = timeoutMs / 1000,
            .tv_usec = (timeoutMs % 1000) * 1000
        };
        int ready = select(sClient + 1, NULL, &writable, NULL, &timeout);
        if (ready <= 0) {
            if (ready == 0) errno = ETIMEDOUT;
            int connectionError = errno;
            close(sClient);
            freeaddrinfo(results);
            errno = connectionError;
            return -1;
        }
        int socketError = 0;
        socklen_t errorLength = sizeof(socketError);
        if (getsockopt(sClient, SOL_SOCKET, SO_ERROR,
                       &socketError, &errorLength) < 0 || socketError != 0) {
            if (socketError != 0) errno = socketError;
            int connectionError = errno;
            close(sClient);
            freeaddrinfo(results);
            errno = connectionError;
            return -1;
        }
    }

    if (fcntl(sClient, F_SETFL, flags) < 0) {
        close(sClient);
        freeaddrinfo(results);
        return -1;
    }
    struct timeval ioTimeout = {
        .tv_sec = timeoutMs / 1000,
        .tv_usec = (timeoutMs % 1000) * 1000
    };
    if (setsockopt(sClient, SOL_SOCKET, SO_RCVTIMEO,
                   &ioTimeout, sizeof(ioTimeout)) < 0 ||
        setsockopt(sClient, SOL_SOCKET, SO_SNDTIMEO,
                   &ioTimeout, sizeof(ioTimeout)) < 0) {
        close(sClient);
        freeaddrinfo(results);
        return -1;
    }
    freeaddrinfo(results);
    return sClient;

}



int Send(int sSocket,char* data,int taille){
    if (sSocket < 0 || data == NULL || taille <= 0)
    {
        return -1;
    }
    if (taille > TAILLE_MAX_DATA)
    {
        return -2;
    }
    char header[sizeof("10000\n")];
    int headerLength = snprintf(header, sizeof(header), "%d\n", taille);
    if (headerLength < 0 || (size_t)headerLength >= sizeof(header))
        return -3;
    if (writeAll(sSocket, header, (size_t)headerLength) != 0 ||
        writeAll(sSocket, data, (size_t)taille) != 0)
        return -3;
    return taille;
}


int Receive(int sSocket,char* data){
    if (sSocket < 0 || data == NULL)
    {
        return -1;
    }
    char header[sizeof("10000")];
    size_t headerLength = 0;
    char character = '\0';
    while (1) {
        ssize_t result = read(sSocket, &character, 1);
        if (result < 0 && errno == EINTR)
            continue;
        if (result != 1)
            return -2;
        if (character == '\n')
            break;
        if (headerLength >= sizeof(header) - 1)
            return -3;
        header[headerLength++] = character;
    }
    if (character != '\n' || headerLength == 0) {
        return -2;
    }

    header[headerLength] = '\0';
    char *end;
    errno = 0;
    long tailleLong = strtol(header, &end, 10);
    if (errno != 0 || *end != '\0' || tailleLong < 1 ||
        tailleLong > TAILLE_MAX_DATA)
        return -3;
    int taille = (int)tailleLong;
    if (readAll(sSocket, data, (size_t)taille) != 0)
    {
        return -3;
    }
    return taille;
}
