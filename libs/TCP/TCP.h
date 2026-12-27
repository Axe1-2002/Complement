#ifndef TCP_H
#define TCP_H

#define TAILLE_MAX_DATA 10000
#define IPV4_STRING_SIZE 16

#ifdef __cplusplus
extern "C" {
#endif

int ServerSocket(int port);


int Accept(int sEcoute, char *ipClient);


int ClientSocket(char* ipServeur,int portServeur);
int ClientSocketTimeout(char* ipServeur,int portServeur,int timeoutMs);


int Send(int sSocket,char* data,int taille);
int Receive(int sSocket,char* data);

#ifdef __cplusplus
}
#endif

#endif