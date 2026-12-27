
QT_PKG ?= $(shell pkg-config --exists Qt6Widgets && echo Qt6Widgets || echo Qt5Widgets)
CXX ?= g++
CC ?= gcc
MOC ?= $(shell if test "$(QT_PKG)" = Qt6Widgets; then pkg-config --variable=libexecdir Qt6Core; else pkg-config --variable=host_bins Qt5Core; fi)/moc
JAVAC ?= javac
JAVA ?= java
JAR ?= jar
MVN ?= mvn
JAVA_RELEASE ?= 17
HOST ?= localhost
PORT_ENCODING ?= 5000
PORT_PAYMENT ?= 5001
PORT_PAYMENT_SECURE ?= 5002
JAVA_CONFIG ?= serveurJava/serveur.local.properties
JAVA_CONFIG_SECURE ?= serveurJava/serveur.secure.properties

JAVA_LIB_SOURCES := $(shell find libs/java -name '*.java')
JAVA_PROTOCOLS := build/java-libs/axal-protocols.jar
SERVEUR_JAVA_SOURCES := $(shell find serveurJava/src -type f) serveurJava/pom.xml $(JAVA_LIB_SOURCES)
JAVA_SOURCES := $(shell find client_Encodage_java/src/main/java -name '*.java')
CLIENT_ACHAT_SOURCES := $(shell find client_achat/src/main/java -name '*.java')
CLIENT_ACHAT_SECURISE_SOURCES := $(shell find client_achat_securise/src/main/java -name '*.java')
CLIENT_MAIL_SOURCES := $(shell find client_mail/src -type f) client_mail/pom.xml

QT_CFLAGS := $(shell pkg-config --cflags $(QT_PKG) 2>/dev/null)
QT_LIBS := $(shell pkg-config --libs $(QT_PKG) 2>/dev/null)

MYSQL_CFLAGS := $(shell mysql_config --cflags 2>/dev/null)
MYSQL_LIBS := $(shell mysql_config --libs 2>/dev/null)

CPPFLAGS += -Iclient_Encodage_c -Ilibs/OBEP -Ilibs/TCP $(QT_CFLAGS)
CFLAGS += -std=c11 -Wall -Wextra
CXXFLAGS += -std=c++17 -Wall -Wextra


ENCODAGE_C_SOURCES := \
	client_Encodage_c/main.cpp \
	client_Encodage_c/mainwindowclientbookencoder.cpp \
	libs/OBEP/OBEP.c \
	libs/TCP/TCP.c

ENCODAGE_C_OBJECTS := \
	build/encodage-c/main.o \
	build/encodage-c/mainwindowclientbookencoder.o \
	build/encodage-c/OBEP.o \
	build/encodage-c/TCP.o \
	build/encodage-c/moc_mainwindowclientbookencoder.o


SERVER_SOURCES := \
	serveur_encodage_c/server.c \
	libs/OBEP/OBEP.c \
	libs/OBEP/OBEP_Server.c \
	libs/TCP/TCP.c



.PHONY: all encodage-c java-libs client-java client-achat client-achat-securise client-mail server server-java run-client-java run-client-achat run-client-achat-securise run-client-mail run-server-java run-server-java-secure run-server check-java clean

all: encodage-c client-java client-achat client-achat-securise client-mail server server-java

encodage-c: build/encodage-c/encodage-c

java-libs: $(JAVA_PROTOCOLS)

client-java: build/client-java/.stamp

client-achat: build/client-achat/.stamp

client-achat-securise: build/client-achat-securise/.stamp

client-mail: client_mail/target/client-mail-1.0-SNAPSHOT.jar

server: build/server/server


build/encodage-c/encodage-c: $(ENCODAGE_C_OBJECTS)
	@mkdir -p $(@D)
	$(CXX) $(CXXFLAGS) -o $@ $^ $(QT_LIBS)

build/encodage-c/main.o: client_Encodage_c/main.cpp client_Encodage_c/mainwindowclientbookencoder.h
	@mkdir -p $(@D)
	$(CXX) $(CPPFLAGS) $(CXXFLAGS) -c $< -o $@

build/encodage-c/mainwindowclientbookencoder.o: client_Encodage_c/mainwindowclientbookencoder.cpp client_Encodage_c/mainwindowclientbookencoder.h client_Encodage_c/ui_mainwindowclientbookencoder.h libs/OBEP/OBEP.h libs/TCP/TCP.h
	@mkdir -p $(@D)
	$(CXX) $(CPPFLAGS) $(CXXFLAGS) -c $< -o $@

build/encodage-c/OBEP.o: libs/OBEP/OBEP.c libs/OBEP/OBEP.h
	@mkdir -p $(@D)
	$(CC) $(CPPFLAGS) $(CFLAGS) -c $< -o $@

build/encodage-c/TCP.o: libs/TCP/TCP.c libs/TCP/TCP.h
	@mkdir -p $(@D)
	$(CC) $(CPPFLAGS) $(CFLAGS) -c $< -o $@

build/encodage-c/moc_mainwindowclientbookencoder.o: build/encodage-c/moc_mainwindowclientbookencoder.cpp
	@mkdir -p $(@D)
	$(CXX) $(CPPFLAGS) $(CXXFLAGS) -c $< -o $@

build/encodage-c/moc_mainwindowclientbookencoder.cpp: client_Encodage_c/mainwindowclientbookencoder.h
	@mkdir -p $(@D)
	$(MOC) $< -o $@


$(JAVA_PROTOCOLS): $(JAVA_LIB_SOURCES)
	@mkdir -p build/java-libs/classes
	$(JAVAC) --release $(JAVA_RELEASE) -Xlint:all -d build/java-libs/classes $(JAVA_LIB_SOURCES)
	$(JAR) --create --file $@ -C build/java-libs/classes .

build/client-java/.stamp: $(JAVA_SOURCES) $(JAVA_PROTOCOLS)
	@mkdir -p $(@D)
	$(JAVAC) --release $(JAVA_RELEASE) -Xlint:all -cp $(JAVA_PROTOCOLS) -d $(@D) $(JAVA_SOURCES)
	@touch $@

build/client-achat/.stamp: $(CLIENT_ACHAT_SOURCES) $(JAVA_PROTOCOLS)
	@mkdir -p $(@D)
	$(JAVAC) --release $(JAVA_RELEASE) -Xlint:all -cp $(JAVA_PROTOCOLS) -d $(@D) $(CLIENT_ACHAT_SOURCES)
	@touch $@

build/client-achat-securise/.stamp: $(CLIENT_ACHAT_SECURISE_SOURCES) $(JAVA_PROTOCOLS)
	@mkdir -p $(@D)
	$(JAVAC) --release $(JAVA_RELEASE) -Xlint:all -cp $(JAVA_PROTOCOLS) -d $(@D) $(CLIENT_ACHAT_SECURISE_SOURCES)
	@touch $@

server-java: serveurJava/target/serveurachat-1.0-SNAPSHOT.jar

client_mail/target/client-mail-1.0-SNAPSHOT.jar: $(CLIENT_MAIL_SOURCES)
	$(MVN) -B -ntp -f client_mail/pom.xml package

serveurJava/target/serveurachat-1.0-SNAPSHOT.jar: $(SERVEUR_JAVA_SOURCES)
	$(MVN) -B -ntp -f serveurJava/pom.xml package

run-client-java: client-java
	$(JAVA) -cp 'build/client-java:$(JAVA_PROTOCOLS)' com.hepl.axal.client.encodage.ClientEncodage $(HOST) $(PORT_ENCODING)

run-client-achat: client-achat
	$(JAVA) -cp 'build/client-achat:$(JAVA_PROTOCOLS)' com.hepl.axal.client.achat.ClientAchat $(HOST) $(PORT_PAYMENT)

run-client-achat-securise: client-achat-securise
	$(JAVA) -cp 'build/client-achat-securise:$(JAVA_PROTOCOLS)' com.hepl.axal.client.achat.securise.ClientAchatSecurise $(HOST) $(PORT_PAYMENT_SECURE)

run-client-mail: client-mail
	$(JAVA) -jar client_mail/target/client-mail-1.0-SNAPSHOT.jar

run-server-java: server-java
	$(JAVA) -jar serveurJava/target/serveurachat-1.0-SNAPSHOT.jar $(JAVA_CONFIG)

run-server-java-secure: server-java
	$(JAVA) -jar serveurJava/target/serveurachat-1.0-SNAPSHOT.jar $(JAVA_CONFIG_SECURE)

run-server: server
	cd serveur_encodage_c && ../build/server/server

check-java: java-libs client-java client-achat client-achat-securise client-mail server-java


build/server/server: $(SERVER_SOURCES) libs/OBEP/OBEP.h libs/TCP/TCP.h
	@mkdir -p $(@D)
	$(CC) $(CFLAGS) -pthread \
		-Ilibs/OBEP -Ilibs/TCP $(MYSQL_CFLAGS) \
		$(SERVER_SOURCES) -o $@ $(MYSQL_LIBS)


clean:
	rm -rf build/encodage-c build/java-libs build/client-java build/client-achat build/client-achat-securise build/server build/server-java serveurJava/target client_mail/target
