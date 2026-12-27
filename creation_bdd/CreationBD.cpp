#include <stdio.h>
#include <stdlib.h>
#include <mysql.h>
#include <time.h>
#include <string.h>

typedef struct {
  int  id;
  char last_name[20];
  char first_name[20];
  char birth_date[20];
} AUTHOR;

typedef struct {
  int  id;
  char name[20];
} SUBJECT;

typedef struct {
  int   id;
  int   author_id;
  int   subject_id;
  char  title[100];
  char  isbn[20];
  int   page_count;
  int   stock_quantity;
  float price;
  int   publish_year;
} BOOK;

AUTHOR authors[] = {
  {-1,"Werber","Bernard","1961-09-18"},
  {-1,"Brown","Dan","1964-06-22"},
  {-1,"Herbert","Frank","1920-10-08"},
  {-1,"Cixin","Liu","1963-06-23"},
  {-1,"Delannoy","Claude","1946-01-06"},
  {-1,"Le Cun","Yan","1960-07-08"},
  {-1,"Verne","Jules","1828-02-08"},
  {-1,"Harris","Thomas","1940-09-022"}
};
int nbAuthors = 8;

SUBJECT subjects[] = {
  {-1,"Science-Fiction"},
  {-1,"Thriller"},
  {-1,"Informatique"}
};
int nbSubjects = 3;

BOOK books[] = {
  {-1,1,1,"Les Thanatonautes","978-2253139225",505,3,9.70f,1999},
  {-1,1,1,"Les Fourmis","978-2253063339",312,10,9.99f,1998},
  {-1,1,1,"La boite de Pandore","978-2253934332",576,1,9.70f,2020},
  {-1,2,2,"Da Vinci Code","978-2709624930",574,6,22.90f,2004},
  {-1,2,2,"Anges et demons","978-2253093008",720,2,10.40f,2015},
  {-1,3,1,"Dune","978-2266320481",928,13,11.95f,2021},
  {-1,4,1,"Le probleme a trois corps","978-2330181055",512,0,11.00f,2024},
  {-1,5,3,"Programmer en C++ moderne: De C++11 a C++20","978-2212678956",848,1,38.00f,2019},
  {-1,5,3,"Programmer en Java","978-2212118896",916,8,71.18f,2016},
  {-1,6,3,"Quand la machine apprend","978-2415006563",394,2,11.50f,2023},
  {-1,7,1,"Vingt mille lieues sous les mers","978-2253006329",606,11,6.70f,2001},
  {-1,3,1,"Les heretiques de Dune","978-2221264577",598,2,24.90f,2023},
  {-1,8,2,"Le silence des agneaux","978-2266208949",377,17,7.70f,2015}
};
int nbBooks = 13;

void finish_with_error(MYSQL *con);

int main(int argc,char *argv[])
{

  printf("Connection a la BD...\n");
  MYSQL* connexionBD = mysql_init(NULL);
  mysql_real_connect(connexionBD,"docker0.azernet.xyz","root","ppbM7rg0yDLd9HlFRnYo62hDMWkkR6cw","books",3319,0,0);


  if (mysql_query(connexionBD, "DROP TABLE IF EXISTS books;")) {
    finish_with_error(connexionBD);
  }


  if (mysql_query(connexionBD, "DROP TABLE IF EXISTS authors;")) {
    finish_with_error(connexionBD);
  }


  if (mysql_query(connexionBD, "DROP TABLE IF EXISTS subjects;")) {
    finish_with_error(connexionBD);
  }


  printf("Creation de la table authors...\n");
  if (mysql_query(connexionBD,"CREATE TABLE authors ("
                      "id INT(4) AUTO_INCREMENT PRIMARY KEY, "
                      "last_name VARCHAR(20), "
                      "first_name VARCHAR(20), "
                      "birth_date DATE);")) {
    finish_with_error(connexionBD);
  }


  printf("Creation de la table subjects...\n");
  if (mysql_query(connexionBD,"CREATE TABLE subjects ("
                      "id INT(4) AUTO_INCREMENT PRIMARY KEY, "
                      "name VARCHAR(20));")) {
    finish_with_error(connexionBD);
  }


  printf("Creation de la table books...\n");
  if (mysql_query(connexionBD, "CREATE TABLE books ("
                       "id INT(4) AUTO_INCREMENT PRIMARY KEY, "
                       "author_id INT, "
                       "subject_id INT, "
                       "title VARCHAR(100), "
                       "isbn VARCHAR(20), "
                       "page_count INT, "
                       "stock_quantity INT, "
                       "price DECIMAL(10, 2), "
                       "publish_year INT, "
                       "FOREIGN KEY (author_id) REFERENCES authors(id), "
                       "FOREIGN KEY (subject_id) REFERENCES subjects(id));")) {
    finish_with_error(connexionBD);
  }


  printf("Ajout de %d auteurs la table authors...\n",nbAuthors);
  char request[256];
  for (int i=0 ; i<nbAuthors ; i++) {
    sprintf(request,"insert into authors values (NULL,'%s','%s','%s');",
      authors[i].last_name,authors[i].first_name,authors[i].birth_date);
    if (mysql_query(connexionBD,request) ) {
      finish_with_error(connexionBD);
    }
  }



  printf("Ajout de %d sujets la table subjects...\n",nbSubjects);
  for (int i=0 ; i<nbSubjects ; i++) {
    sprintf(request,"insert into subjects values (NULL,'%s');",subjects[i].name);
    if (mysql_query(connexionBD,request)) {
      finish_with_error(connexionBD);
    }
  }



  printf("Ajout de %d livres la table books...\n",nbBooks);
  for (int i=0 ; i<nbBooks ; i++) {
    sprintf(request,"INSERT INTO books (author_id, subject_id, title, isbn, page_count, stock_quantity, price, publish_year) VALUES (%d, %d, '%s', '%s', %d, %d, %f, %d);",
      books[i].author_id,books[i].subject_id,books[i].title,books[i].isbn,books[i].page_count,books[i].stock_quantity,books[i].price,books[i].publish_year);
    if (mysql_query(connexionBD,request)) {
      finish_with_error(connexionBD);
    }
  }


  mysql_close(connexionBD);
  exit(0);
}

void finish_with_error(MYSQL *con) {
  fprintf(stderr, "%s\n", mysql_error(con));
  mysql_close(con);
  exit(1);
}