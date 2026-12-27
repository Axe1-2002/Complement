#ifndef OBEP_H
#define OBEP_H

#include <stdbool.h>
#include <stddef.h>

#define OBEP_MAX_MESSAGE 10000
#define NB_MAX_CLIENTS 1000

typedef struct {
    int id;
    char lastName[30];
    char firstName[30];
} Author;

typedef struct {
    int id;
    char name[50];
} Subject;

#ifdef __cplusplus
extern "C" {
#endif

bool OBEP_Escape(const char *source, char *destination, size_t capacity);
bool OBEP_Unescape(char *champ);

bool OBEP_BuildLogin(char *buffer, size_t capacity,
                     const char *login, const char *password);
bool OBEP_BuildLogout(char *buffer, size_t capacity);
bool OBEP_BuildGetAuthors(char *buffer, size_t capacity);
bool OBEP_BuildGetSubjects(char *buffer, size_t capacity);
bool OBEP_BuildAddAuthor(char *buffer, size_t capacity,
                         const char *lastName, const char *firstName,
                         const char *birthDate);
bool OBEP_BuildAddSubject(char *buffer, size_t capacity, const char *name);
bool OBEP_BuildAddBook(char *buffer, size_t capacity,
                       int authorId, int subjectId, const char *title,
                       const char *isbn, int pageCount, int stockQuantity,
                       float price, int publishYear);

int OBEP_Decode(char *message, char *champs[], int maxChamps);

int OBEP_ResponseStatus(const char *commande, char *champs[], int nbChamps);
int OBEP_ResponseId(const char *commande, char *champs[], int nbChamps);
Author *OBEP_ParseAuthors(char *champs[], int nbChamps, int *count);
Subject *OBEP_ParseSubjects(char *champs[], int nbChamps, int *count);

bool OBEP(char *requete, char *reponse, size_t reponseCapacity, int socket);

bool OBEP_INIT_DB(const char *host, const char *user,
                  const char *password, const char *database, int port);
void OBEP_CLOSE_BD(void);
void OBEP_LOGOUT(int socket);
bool OBEP_LOGIN(const char *user, const char *password);
Author *OBEP_GET_AUTHORS(int *count);
Subject *OBEP_GET_SUBJECTS(int *count);
int OBEP_ADD_AUTHOR(const char *lastName, const char *firstName,
                    const char *birthDate);
int OBEP_ADD_SUBJECT(const char *name);
int OBEP_ADD_BOOK(int authorId, int subjectId, const char *title,
                  const char *isbn, int pageCount, int stockQuantity,
                  float price, int publishYear);

#ifdef __cplusplus
}
#endif
#endif
