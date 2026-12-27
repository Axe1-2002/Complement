#include "mainwindowclientbookencoder.h"
#include "ui_mainwindowclientbookencoder.h"
#include "OBEP.h"
#include "TCP.h"
#include "unistd.h"
#include <QInputDialog>
#include <QMessageBox>
#include <cstdlib>
#include <cstdio>
#include <cstring>
#include <cerrno>
using namespace std;

namespace {
constexpr char SERVER_ADDRESS[] = "alpha.azernet.xyz";
constexpr int SERVER_PORT = 5000;
constexpr int NETWORK_TIMEOUT_MS = 10000;
constexpr int MAX_RESPONSE_FIELDS = 10000;
}

MainWindowClientBookEncoder::MainWindowClientBookEncoder(QWidget *parent)
    : QMainWindow(parent)
    , ui(new Ui::MainWindowClientBookEncoder)
{
    ui->setupUi(this);

    ui->tableWidgetEncodedBooks->setColumnCount(9);
    ui->tableWidgetEncodedBooks->setRowCount(0);
    QStringList labelsTableEmployes;
    labelsTableEmployes << "Id" << "Titre" << "Auteur" << "Sujet" << "ISBN" << "Pages" << "Année" << "Prix" << "Stock";
    ui->tableWidgetEncodedBooks->setHorizontalHeaderLabels(labelsTableEmployes);
    ui->tableWidgetEncodedBooks->horizontalHeader()->setVisible(true);
    ui->tableWidgetEncodedBooks->horizontalHeader()->setStretchLastSection(true);
    ui->tableWidgetEncodedBooks->verticalHeader()->setVisible(false);
    ui->tableWidgetEncodedBooks->horizontalHeader()->setStyleSheet("background-color: lightyellow");
    int columnWidths[] = {35, 250, 200, 200, 150, 50, 50, 50, 40};
    for (int col = 0; col < 9; ++col)
        ui->tableWidgetEncodedBooks->setColumnWidth(col, columnWidths[col]);

    this->logoutOk();
}

MainWindowClientBookEncoder::~MainWindowClientBookEncoder() {
    closeConnection();
    delete ui;
}

void MainWindowClientBookEncoder::addTupleTableBooks(int id,
                                                     string title,
                                                     string author,
                                                     string subject,
                                                     string isbn,
                                                     int pageCount,
                                                     int publishYear,
                                                     float price,
                                                     int stockQuantity)
{
    int nb = ui->tableWidgetEncodedBooks->rowCount();
    nb++;
    ui->tableWidgetEncodedBooks->setRowCount(nb);
    ui->tableWidgetEncodedBooks->setRowHeight(nb-1,10);

    QTableWidgetItem *item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::number(id));
    ui->tableWidgetEncodedBooks->setItem(nb-1,0,item);

    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setText(QString::fromStdString(title));
    ui->tableWidgetEncodedBooks->setItem(nb-1,1,item);

    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::fromStdString(author));
    ui->tableWidgetEncodedBooks->setItem(nb-1,2,item);

    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::fromStdString(subject));
    ui->tableWidgetEncodedBooks->setItem(nb-1,3,item);

    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::fromStdString(isbn));
    ui->tableWidgetEncodedBooks->setItem(nb-1,4,item);

    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::number(pageCount));
    ui->tableWidgetEncodedBooks->setItem(nb-1,5,item);

    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::number(publishYear));
    ui->tableWidgetEncodedBooks->setItem(nb-1,6,item);

    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::number(price));
    ui->tableWidgetEncodedBooks->setItem(nb-1,7,item);

    item = new QTableWidgetItem;
    item->setFlags(item->flags() & ~Qt::ItemIsSelectable);
    item->setTextAlignment(Qt::AlignCenter);
    item->setText(QString::number(stockQuantity));
    ui->tableWidgetEncodedBooks->setItem(nb-1,8,item);
}

void MainWindowClientBookEncoder::clearTableBooks() {
    ui->tableWidgetEncodedBooks->setRowCount(0);
}


void MainWindowClientBookEncoder::addComboBoxAuthors(string author){
    ui->comboBoxAuthors->addItem(QString::fromStdString(author));
}

string MainWindowClientBookEncoder::getSelectionAuthor() const {
    return ui->comboBoxAuthors->currentText().toStdString();
}

void MainWindowClientBookEncoder::clearComboBoxAuthors() {
    ui->comboBoxAuthors->clear();
}

void MainWindowClientBookEncoder::addComboBoxSubjects(string subject){
    ui->comboBoxSubjects->addItem(QString::fromStdString(subject));
}

string MainWindowClientBookEncoder::getSelectionSubject() const {
    return ui->comboBoxSubjects->currentText().toStdString();
}

void MainWindowClientBookEncoder::clearComboBoxSubjects() {
    ui->comboBoxSubjects->clear();
}


string MainWindowClientBookEncoder::getTitle() const {
    return ui->lineEditTitle->text().toStdString();
}

string MainWindowClientBookEncoder::getIsbn() const {
    return ui->lineEditIsbn->text().toStdString();
}

int MainWindowClientBookEncoder::getPageCount() const {
    return ui->spinBoxPageCount->value();
}

float MainWindowClientBookEncoder::getPrice() const {
    return ui->doubleSpinBoxPrice->value();
}

int MainWindowClientBookEncoder::getPublishYear() const {
    return ui->spinBoxPublishYear->value();
}

int MainWindowClientBookEncoder::getStockQuantity() const {
    return ui->spinBoxStockQuantity->value();
}

void MainWindowClientBookEncoder::loginOk() {
    ui->pushButtonClear->setEnabled(true);
    ui->pushButtonAddBook->setEnabled(true);
    ui->pushButtonAddAuthor->setEnabled(true);
    ui->pushButtonAddSubject->setEnabled(true);
    ui->actionLogin->setEnabled(false);
    ui->actionLogout->setEnabled(true);
}

void MainWindowClientBookEncoder::logoutOk() {
    ui->pushButtonClear->setEnabled(false);
    ui->pushButtonAddBook->setEnabled(false);
    ui->pushButtonAddAuthor->setEnabled(false);
    ui->pushButtonAddSubject->setEnabled(false);
    ui->actionLogin->setEnabled(true);
    ui->actionLogout->setEnabled(false);
    clearTableBooks();
    clearComboBoxAuthors();
    clearComboBoxSubjects();
    on_pushButtonClear_clicked();
}

void MainWindowClientBookEncoder::dialogMessage(const string& title,const string& message) {
   QMessageBox::information(this,QString::fromStdString(title),QString::fromStdString(message));
}

void MainWindowClientBookEncoder::dialogError(const string& title,const string& message) {
   QMessageBox::critical(this,QString::fromStdString(title),QString::fromStdString(message));
}


string MainWindowClientBookEncoder::dialogInputText(const string& title,const string& question) {
    return QInputDialog::getText(this,QString::fromStdString(title),QString::fromStdString(question)).toStdString();
}


int MainWindowClientBookEncoder::dialogInputInt(const string& title,const string& question) {
    return QInputDialog::getInt(this,QString::fromStdString(title),QString::fromStdString(question));
}


void MainWindowClientBookEncoder::on_pushButtonAddAuthor_clicked() {
    string lastName = this->dialogInputText("Nouvel auteur","Nom ?");
    string firstName = this->dialogInputText("Nouvel auteur","Prénom ?");
    string birthDate = this->dialogInputText("Nouvel auteur","Date de naissance (yyyy-mm-dd) ?");

    char request[TAILLE_MAX_DATA + 1];
    char response[TAILLE_MAX_DATA + 1];
    if (!OBEP_BuildAddAuthor(request, sizeof(request), lastName.c_str(),
                             firstName.c_str(), birthDate.c_str())) {
        dialogError("Ajout d'auteur", "Les données saisies sont invalides.");
        return;
    }
    if (!exchange(request, response, sizeof(response)))
        return;

    char *fields[MAX_RESPONSE_FIELDS];
    int fieldCount = OBEP_Decode(response, fields, MAX_RESPONSE_FIELDS);
    int id = OBEP_ResponseId("ADD_AUTHOR", fields, fieldCount);
    if (id < 0) {
        dialogError("Ajout d'auteur",
                    fieldCount >= 3 ? fields[2] : "Réponse invalide.");
        return;
    }
    if (!loadAuthors())
        return;
    dialogMessage("Ajout d'auteur", "Auteur ajouté.");
}

void MainWindowClientBookEncoder::on_pushButtonAddSubject_clicked() {
    string name = this->dialogInputText("Nouveau sujet","Nom ?");

    char request[TAILLE_MAX_DATA + 1];
    char response[TAILLE_MAX_DATA + 1];
    if (!OBEP_BuildAddSubject(request, sizeof(request), name.c_str())) {
        dialogError("Ajout de sujet", "Le nom saisi est invalide.");
        return;
    }
    if (!exchange(request, response, sizeof(response)))
        return;

    char *fields[MAX_RESPONSE_FIELDS];
    int fieldCount = OBEP_Decode(response, fields, MAX_RESPONSE_FIELDS);
    int id = OBEP_ResponseId("ADD_SUBJECT", fields, fieldCount);
    if (id < 0) {
        dialogError("Ajout de sujet",
                    fieldCount >= 3 ? fields[2] : "Réponse invalide.");
        return;
    }
    if (!loadSubjects())
        return;
    dialogMessage("Ajout de sujet", "Sujet ajouté.");
}

void MainWindowClientBookEncoder::on_pushButtonAddBook_clicked() {
    bool authorValid = false;
    bool subjectValid = false;
    int authorId = ui->comboBoxAuthors->currentData().toInt(&authorValid);
    int subjectId = ui->comboBoxSubjects->currentData().toInt(&subjectValid);
    if (!authorValid || !subjectValid) {
        dialogError("Ajout de livre", "Sélectionnez un auteur et un sujet.");
        return;
    }

    char request[TAILLE_MAX_DATA + 1];
    char response[TAILLE_MAX_DATA + 1];
    if (!OBEP_BuildAddBook(request, sizeof(request), authorId, subjectId,
                           getTitle().c_str(), getIsbn().c_str(), getPageCount(),
                           getStockQuantity(), getPrice(), getPublishYear())) {
        dialogError("Ajout de livre", "Les données saisies sont invalides.");
        return;
    }
    if (!exchange(request, response, sizeof(response)))
        return;

    char *fields[MAX_RESPONSE_FIELDS];
    int fieldCount = OBEP_Decode(response, fields, MAX_RESPONSE_FIELDS);
    int id = OBEP_ResponseId("ADD_BOOK", fields, fieldCount);
    if (id < 0) {
        dialogError("Ajout de livre",
                    fieldCount >= 3 ? fields[2] : "Réponse invalide.");
        return;
    }
    addTupleTableBooks(id, getTitle(), getSelectionAuthor(), getSelectionSubject(),
                       getIsbn(), getPageCount(), getPublishYear(), getPrice(),
                       getStockQuantity());
    dialogMessage("Ajout de livre", "Livre ajouté.");
}

void MainWindowClientBookEncoder::on_pushButtonClear_clicked() {
    ui->lineEditTitle->clear();
    ui->lineEditIsbn->clear();
    ui->spinBoxPageCount->setValue(0);
    ui->doubleSpinBoxPrice->setValue(0);
    ui->spinBoxPublishYear->setValue(0);
    ui->spinBoxStockQuantity->setValue(0);
}

void MainWindowClientBookEncoder::on_actionLogin_triggered() {
    string login = this->dialogInputText("Entrée en session","Login ?");
    string password = this->dialogInputText("Entrée en session","Password ?");
    if (login.empty() || password.empty())
        return;

    socket = ClientSocketTimeout(const_cast<char *>(SERVER_ADDRESS), SERVER_PORT,
                                 NETWORK_TIMEOUT_MS);
    if (socket < 0) {
        std::fprintf(stderr, "[client C] Connexion à %s:%d impossible : %s\n",
                     SERVER_ADDRESS, SERVER_PORT, std::strerror(errno));
        dialogError("Entrée en session",
                    errno == ETIMEDOUT
                        ? "Délai dépassé lors de la connexion au serveur."
                        : "Connexion au serveur impossible.");
        return;
    }
    std::fprintf(stderr, "[client C] Connexion TCP établie avec %s:%d\n",
                 SERVER_ADDRESS, SERVER_PORT);

    char request[TAILLE_MAX_DATA + 1];
    char response[TAILLE_MAX_DATA + 1];
    if (!OBEP_BuildLogin(request, sizeof(request), login.c_str(), password.c_str())) {
        std::fprintf(stderr, "[client C] Construction de LOGIN impossible (entrée invalide).\n");
        dialogError("Entrée en session", "Les identifiants sont invalides.");
        closeConnection();
        return;
    }
    if (!exchange(request, response, sizeof(response))) {
        closeConnection();
        return;
    }

    char *fields[MAX_RESPONSE_FIELDS];
    int fieldCount = OBEP_Decode(response, fields, MAX_RESPONSE_FIELDS);
    if (OBEP_ResponseStatus("LOGIN", fields, fieldCount) != 1) {
        std::fprintf(stderr, "[client C] Réponse LOGIN refusée ou invalide (décodage=%d).\n",
                     fieldCount);
        dialogError("Entrée en session",
                    fieldCount >= 3 ? fields[2] : "Réponse invalide.");
        closeConnection();
        return;
    }
    if (!loadAuthors() || !loadSubjects()) {
        closeConnection();
        return;
    }
    this->loginOk();
}

void MainWindowClientBookEncoder::on_actionLogout_triggered() {
    char request[TAILLE_MAX_DATA + 1];
    char response[TAILLE_MAX_DATA + 1];
    if (socket >= 0 && OBEP_BuildLogout(request, sizeof(request)) &&
        exchange(request, response, sizeof(response))) {
        char *fields[10];
        int fieldCount = OBEP_Decode(response, fields, 10);
        if (OBEP_ResponseStatus("LOGOUT", fields, fieldCount) != 1)
            dialogError("Fermeture de session", "Réponse invalide.");
    }
    closeConnection();
    this->logoutOk();
}

void MainWindowClientBookEncoder::on_actionQuitter_triggered(){
    QApplication::exit(0);
}

bool MainWindowClientBookEncoder::exchange(const char *request, char *response,
                                           int responseCapacity)
{
    if (socket < 0 || !request || !response || responseCapacity <= 1) {
        std::fprintf(stderr, "[client C] Échange impossible : arguments ou socket invalides.\n");
        return false;
    }

    const char *separator = std::strchr(request, '#');
    int commandLength = separator ? static_cast<int>(separator - request)
                                  : static_cast<int>(std::strlen(request));
    std::fprintf(stderr, "[client C] Requête complète : %s\n", request);

    int sent = Send(socket, const_cast<char *>(request),
                    static_cast<int>(strlen(request)));
    if (sent < 0) {
        std::fprintf(stderr, "[client C] Échec d'envoi de %.*s (code=%d, errno=%s).\n",
                     commandLength, request, sent, std::strerror(errno));
        dialogError("Communication",
                    errno == EAGAIN || errno == EWOULDBLOCK
                        ? "Délai dépassé lors de l'envoi au serveur."
                        : "Échec de l'envoi au serveur.");
        closeConnection();
        return false;
    }

    errno = 0;
    int received = Receive(socket, response);
    if (received < 0 || received >= responseCapacity) {
        std::fprintf(stderr, "[client C] Réponse invalide pour %.*s (code=%d, errno=%s).\n",
                     commandLength, request, received, std::strerror(errno));
        dialogError("Communication",
                    received == -2 && (errno == EAGAIN || errno == EWOULDBLOCK)
                        ? "Délai dépassé : le serveur ne répond pas."
                        : received == -2
                            ? "Le serveur a fermé la connexion."
                            : "Réponse du serveur invalide.");
        closeConnection();
        return false;
    }
    response[received] = '\0';
    std::fprintf(stderr, "[client C] Réponse complète (%d octets) : %s\n",
                 received, response);
    return true;
}

bool MainWindowClientBookEncoder::loadAuthors()
{
    char request[TAILLE_MAX_DATA + 1];
    char response[TAILLE_MAX_DATA + 1];
    if (!OBEP_BuildGetAuthors(request, sizeof(request)) ||
        !exchange(request, response, sizeof(response)))
        return false;

    char *fields[MAX_RESPONSE_FIELDS];
    int fieldCount = OBEP_Decode(response, fields, MAX_RESPONSE_FIELDS);
    int count = -1;
    Author *authors = OBEP_ParseAuthors(fields, fieldCount, &count);
    if (count < 0) {
        closeConnection();
        dialogError("Auteurs",
                    fieldCount >= 3 ? fields[2] : "Réponse invalide.");
        return false;
    }

    clearComboBoxAuthors();
    for (int i = 0; i < count; ++i) {
        addComboBoxAuthors(string(authors[i].firstName) + " " + authors[i].lastName);
        ui->comboBoxAuthors->setItemData(ui->comboBoxAuthors->count() - 1,
                                         authors[i].id);
    }
    free(authors);
    return true;
}

bool MainWindowClientBookEncoder::loadSubjects()
{
    char request[TAILLE_MAX_DATA + 1];
    char response[TAILLE_MAX_DATA + 1];
    if (!OBEP_BuildGetSubjects(request, sizeof(request)) ||
        !exchange(request, response, sizeof(response)))
        return false;

    char *fields[MAX_RESPONSE_FIELDS];
    int fieldCount = OBEP_Decode(response, fields, MAX_RESPONSE_FIELDS);
    int count = -1;
    Subject *subjects = OBEP_ParseSubjects(fields, fieldCount, &count);
    if (count < 0) {
        closeConnection();
        dialogError("Sujets",
                    fieldCount >= 3 ? fields[2] : "Réponse invalide.");
        return false;
    }

    clearComboBoxSubjects();
    for (int i = 0; i < count; ++i) {
        addComboBoxSubjects(subjects[i].name);
        ui->comboBoxSubjects->setItemData(ui->comboBoxSubjects->count() - 1,
                                          subjects[i].id);
    }
    free(subjects);
    return true;
}

void MainWindowClientBookEncoder::closeConnection()
{
    if (socket >= 0) {
        ::close(socket);
        socket = -1;
    }
    logoutOk();
}
