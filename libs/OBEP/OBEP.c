#include "OBEP.h"

#include <errno.h>
#include <limits.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>


bool OBEP_Escape(const char *source, char *destination, size_t capacity)
{
    if (!source || !destination || capacity == 0)
        return false;

    size_t j = 0;
    for (size_t i = 0; source[i] != '\0'; ++i) {
        const char *escaped = NULL;
        if (source[i] == '#') escaped = "%23";
        else if (source[i] == '%') escaped = "%25";

        if (escaped) {
            if (capacity - j <= 3) return false;
            memcpy(destination + j, escaped, 3);
            j += 3;
        } else {
            if (capacity - j <= 1) return false;
            destination[j++] = source[i];
        }
    }
    destination[j] = '\0';
    return true;
}

bool OBEP_Unescape(char *champ)
{
    if (!champ) return false;

    size_t j = 0;
    for (size_t i = 0; champ[i] != '\0'; ++i) {
        if (champ[i] == '%') {
            if (champ[i + 1] == '\0' || champ[i + 2] == '\0')
                return false;
            if (champ[i + 1] == '2' && champ[i + 2] == '3')
                champ[j++] = '#';
            else if (champ[i + 1] == '2' && champ[i + 2] == '5')
                champ[j++] = '%';
            else
                return false;
            i += 2;
        } else {
            champ[j++] = champ[i];
        }
    }
    champ[j] = '\0';
    return true;
}

 bool construire(const char *commande, const char *champs[], int nbChamps,
                       char *buffer, size_t capacity)
{
    if (!commande || !buffer || capacity == 0 || nbChamps < 0)
        return false;
    buffer[0] = '\0';

    int n = snprintf(buffer, capacity, "%s#", commande);
    if (n < 0 || (size_t)n >= capacity) return false;
    size_t pos = (size_t)n;

    for (int i = 0; i < nbChamps; ++i) {
        if (!champs || !champs[i] || champs[i][0] == '\0') return false;
        if (!OBEP_Escape(champs[i], buffer + pos, capacity - pos))
            return false;
        pos += strlen(buffer + pos);
        if (pos + 1 >= capacity) return false;
        buffer[pos++] = '#';
        buffer[pos] = '\0';
    }
    return true;
}

bool OBEP_BuildLogin(char *buffer, size_t capacity,
                     const char *login, const char *password)
{
    const char *champs[] = {login, password};
    return construire("LOGIN", champs, 2, buffer, capacity);
}

bool OBEP_BuildLogout(char *buffer, size_t capacity)
{
    return construire("LOGOUT", NULL, 0, buffer, capacity);
}

bool OBEP_BuildGetAuthors(char *buffer, size_t capacity)
{
    return construire("GET_AUTHORS", NULL, 0, buffer, capacity);
}

bool OBEP_BuildGetSubjects(char *buffer, size_t capacity)
{
    return construire("GET_SUBJECTS", NULL, 0, buffer, capacity);
}

bool OBEP_BuildAddAuthor(char *buffer, size_t capacity,
                         const char *lastName, const char *firstName,
                         const char *birthDate)
{
    const char *champs[] = {lastName, firstName, birthDate};
    return construire("ADD_AUTHOR", champs, 3, buffer, capacity);
}

bool OBEP_BuildAddSubject(char *buffer, size_t capacity, const char *name)
{
    const char *champs[] = {name};
    return construire("ADD_SUBJECT", champs, 1, buffer, capacity);
}

bool OBEP_BuildAddBook(char *buffer, size_t capacity,
                       int authorId, int subjectId, const char *title,
                       const char *isbn, int pageCount, int stockQuantity,
                       float price, int publishYear)
{
    char a[32], s[32], pages[32], stock[32], prix[64], year[32];
    snprintf(a, sizeof a, "%d", authorId);
    snprintf(s, sizeof s, "%d", subjectId);
    snprintf(pages, sizeof pages, "%d", pageCount);
    snprintf(stock, sizeof stock, "%d", stockQuantity);
    snprintf(prix, sizeof prix, "%.2f", (double)price);
    snprintf(year, sizeof year, "%d", publishYear);
    const char *champs[] = {a, s, title, isbn, pages, stock, prix, year};
    return construire("ADD_BOOK", champs, 8, buffer, capacity);
}

int OBEP_Decode(char *message, char *champs[], int maxChamps)
{
    if (!message || !champs || maxChamps <= 0) return -1;
    size_t longueur = strlen(message);
    if (longueur == 0 || message[longueur - 1] != '#') return -1;

    int nb = 0;
    char *debut = message;
    while (*debut != '\0') {
        char *fin = strchr(debut, '#');
        if (!fin || fin == debut || nb >= maxChamps) return -1;
        *fin = '\0';
        if (!OBEP_Unescape(debut)) return -1;
        champs[nb++] = debut;
        debut = fin + 1;
    }
    return nb;
}

int OBEP_ResponseStatus(const char *commande, char *champs[], int nbChamps)
{
    if (!commande || !champs || nbChamps < 2 || !champs[0] || !champs[1]
        || strcmp(champs[0], commande) != 0)
        return -1;
    if (strcmp(champs[1], "ok") == 0) return 1;
    if (strcmp(champs[1], "ko") == 0) return 0;
    return -1;
}

 bool lireEntier(const char *texte, int *resultat)
{
    if (!texte || !resultat || *texte == '\0') return false;
    char *fin;
    errno = 0;
    long valeur = strtol(texte, &fin, 10);
    if (errno != 0 || *fin != '\0' || valeur < INT_MIN || valeur > INT_MAX)
        return false;
    *resultat = (int)valeur;
    return true;
}

int OBEP_ResponseId(const char *commande, char *champs[], int nbChamps)
{
    if (OBEP_ResponseStatus(commande, champs, nbChamps) != 1 || nbChamps != 3)
        return -1;
    int id;
    if (!lireEntier(champs[2], &id) || id <= 0) return -1;
    return id;
}

Author *OBEP_ParseAuthors(char *champs[], int nbChamps, int *count)
{
    if (!count) return NULL;
    *count = -1;
    if (OBEP_ResponseStatus("GET_AUTHORS", champs, nbChamps) != 1 || nbChamps < 3)
        return NULL;
    int n;
    if (!lireEntier(champs[2], &n) || n < 0 || (size_t)n > (size_t)(nbChamps - 3) / 3
        || nbChamps != 3 + 3 * n)
        return NULL;
    if (n == 0) { *count = 0; return NULL; }

    Author *a = calloc((size_t)n, sizeof(*a));
    if (!a) return NULL;
    for (int i = 0; i < n; ++i) {
        int index = 3 + 3 * i;
        if (!lireEntier(champs[index], &a[i].id) || a[i].id <= 0 ||
            strlen(champs[index + 1]) >= sizeof(a[i].lastName) ||
            strlen(champs[index + 2]) >= sizeof(a[i].firstName)) {
            free(a);
            return NULL;
        }
        strcpy(a[i].lastName, champs[index + 1]);
        strcpy(a[i].firstName, champs[index + 2]);
    }
    *count = n;
    return a;
}

Subject *OBEP_ParseSubjects(char *champs[], int nbChamps, int *count)
{
    if (!count) return NULL;
    *count = -1;
    if (OBEP_ResponseStatus("GET_SUBJECTS", champs, nbChamps) != 1 || nbChamps < 3)
        return NULL;
    int n;
    if (!lireEntier(champs[2], &n) || n < 0 || (size_t)n > (size_t)(nbChamps - 3) / 2
        || nbChamps != 3 + 2 * n)
        return NULL;
    if (n == 0) { *count = 0; return NULL; }

    Subject *s = calloc((size_t)n, sizeof(*s));
    if (!s) return NULL;
    for (int i = 0; i < n; ++i) {
        int index = 3 + 2 * i;
        if (!lireEntier(champs[index], &s[i].id) || s[i].id <= 0 ||
            strlen(champs[index + 1]) >= sizeof(s[i].name)) {
            free(s);
            return NULL;
        }
        strcpy(s[i].name, champs[index + 1]);
    }
    *count = n;
    return s;
}
