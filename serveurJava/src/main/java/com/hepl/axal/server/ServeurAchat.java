package com.hepl.axal.server;

import com.hepl.axal.protocol.bspp.BSPP;
import com.hepl.axal.model.entity.Book;
import com.hepl.axal.model.viewmodel.BookSearchVM;
import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;
import com.hepl.axal.service.AchatService;
import com.hepl.axal.service.MailSender;
import com.hepl.axal.model.dao.ConnectDB;
import com.hepl.axal.model.dao.AuthorDAO;
import com.hepl.axal.model.dao.SubjectDAO;
import com.hepl.axal.model.dao.BookDAO;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.PushbackInputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.sql.Connection;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;

public class ServeurAchat {
    private static final int MAX_CONNECTIONS = 100;
    private static final int TIMEOUT_MS = 10000;
    private static final int POLL_IDLE_MS = 10;
    static final java.util.Set<Integer> clientsActifs = java.util.concurrent.ConcurrentHashMap.newKeySet();
    public static void main(String[] args) throws Exception {
        Properties config = new Properties();
        try (InputStream in = args.length > 0 ? Files.newInputStream(Path.of(args[0]))
                : ServeurAchat.class.getResourceAsStream("/serveur.properties")) {
            if (in == null) throw new IOException("serveur.properties introuvable");
            config.load(in);
        }
        int port = Integer.parseInt(config.getProperty("PORT_PAYMENT"));
        int taillePool = Integer.parseInt(config.getProperty("pool.size"));
        String securePortValue = config.getProperty("PORT_PAYMENT_SECURE");
        final BSPPSServerCredentials secureCredentials;
        if (securePortValue != null && !securePortValue.isBlank()) {
            java.security.Security.insertProviderAt(
                    new org.bouncycastle.jce.provider.BouncyCastleProvider(), 1);
            secureCredentials = BSPPSServerCredentials.load(config);
        } else {
            secureCredentials = null;
        }
        try (ConnectDB db = new ConnectDB(config);
             ServerSocket server = new ServerSocket(port);
             ServerSocket secureServer = securePortValue == null || securePortValue.isBlank()
                     ? null : new ServerSocket(Integer.parseInt(securePortValue))) {
            Connection connection = db.getConnection();
            AuthorDAO authors = new AuthorDAO(connection);
            SubjectDAO subjects = new SubjectDAO(connection);
            BookDAO dao = new BookDAO(connection);
            MailSender mailer = new MailSender(config);
            AchatService achat = new AchatService(connection, mailer);
            ExecutorService pool = Executors.newFixedThreadPool(taillePool);
            BlockingQueue<ClientConnection> fileRequetes = new LinkedBlockingQueue<>();
            Set<ClientConnection> connexions = ConcurrentHashMap.newKeySet();
            Semaphore places = new Semaphore(MAX_CONNECTIONS);
            AtomicBoolean actif = new AtomicBoolean(true);
            for (int i = 0; i < taillePool; i++) {
                pool.execute(() -> traiterFile(fileRequetes, actif));
            }
            System.out.println("Serveur Achat en écoute sur le port " + port);
            if (secureServer != null) {
                System.out.println("Serveur Achat BSPPS en écoute sur le port "
                        + secureServer.getLocalPort());
                com.hepl.axal.model.dao.ClientDAO clientDao =
                        new com.hepl.axal.model.dao.ClientDAO(connection);
                Thread secureListener = new Thread(() -> ServeurAchatSecurise.ecouter(
                        secureServer, dao, achat, clientDao, secureCredentials),
                        "serveur-achat-bspps-listener");
                secureListener.start();
            }
            try {
                while (actif.get()) {
                    Socket socket = server.accept();
                    if (!places.tryAcquire()) { socket.close(); continue; }
                    try {
                        ClientConnection client = new ClientConnection(socket, dao, achat, places, connexions);
                        connexions.add(client);
                        fileRequetes.add(client);
                    } catch (IOException e) {
                        places.release();
                        try { socket.close(); } catch (IOException ignored) { }
                        System.err.println("Connexion client impossible : " + e.getMessage());
                    }
                }
            } finally {
                actif.set(false);
                for (ClientConnection client : connexions) client.fermer();
                pool.shutdownNow();
            }
        }
    }

    private static void traiterFile(BlockingQueue<ClientConnection> file, AtomicBoolean actif) {
        while (actif.get()) {
            ClientConnection client = null;
            try {
                client = file.take();
                if (!client.estPret()) {
                    if (!client.estFermee()) {
                        file.put(client);
                        Thread.sleep(POLL_IDLE_MS);
                    }
                    continue;
                }
                client.traiterRequete();
                if (!client.estFermee()) file.put(client);
            } catch (EOFException e) {
                if (client != null) client.fermer();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (IOException e) {
                if (client != null) client.fermer();
                else if (actif.get()) System.err.println("Traitement BSPP : " + e.getMessage());
            }
        }
    }

    private static final class ClientConnection {
        private final Socket socket;
        private final PushbackInputStream entreeBrute;
        private ObjectOutputStream sortie;
        private final BookDAO dao;
        private final AchatService achat;
        private final Semaphore places;
        private final Set<ClientConnection> connexions;
        private final Session session;
        private ObjectInputStream entree;
        private volatile boolean fermee;

        ClientConnection(Socket socket, BookDAO dao, AchatService achat, Semaphore places,
                   Set<ClientConnection> connexions) throws IOException {
            this.socket = socket;
            this.dao = dao;
            this.achat = achat;
            this.places = places;
            this.connexions = connexions;
            this.session = new Session(socket.getRemoteSocketAddress().toString());
            this.entreeBrute = new PushbackInputStream(socket.getInputStream());
        }

        boolean estFermee() {
            return fermee;
        }

        boolean estPret() throws IOException {
            if (fermee) return false;
            if (entree == null) {
                entree = new ObjectInputStream(entreeBrute);
                sortie = new ObjectOutputStream(socket.getOutputStream());
                sortie.flush();
                System.out.println("Client connecté depuis " + session.adresse
                        + " (" + Thread.currentThread().getName() + ")");
                return false;
            }
            if (entreeBrute.available() > 0) return true;
            try {
                socket.setSoTimeout(1);
                int suivant = entreeBrute.read();
                if (suivant < 0) throw new EOFException();
                entreeBrute.unread(suivant);
                return true;
            } catch (SocketTimeoutException e) {
                return false;
            } finally {
                socket.setSoTimeout(TIMEOUT_MS);
            }
        }

        void traiterRequete() throws IOException {
            BSPP.Request request = BSPP.readRequest(entree);
            BSPP.Response response = traiter(request, dao, achat, session);
            BSPP.write(sortie, response);
        }

        synchronized void fermer() {
            if (fermee) return;
            fermee = true;
            try { socket.close(); } catch (IOException ignored) { }
            connexions.remove(this);
            places.release();
            System.out.println("Client déconnecté depuis " + session.adresse);
            if (session.clientId != 0) {
                try { achat.annuler(session.clientId); }
                catch (Exception e) { System.err.println("Annulation du panier : " + e.getMessage()); }
                clientsActifs.remove(session.clientId);
            }
        }
    }

    static List<BSPP.Book> rechercher(BookDAO dao, BSPP.BookCriteria criteria) throws Exception {
        BookSearchVM vm = new BookSearchVM(null, criteria.title, null, null, criteria.subject,
                criteria.maximumPrice == null ? null : BigDecimal.valueOf(criteria.maximumPrice), criteria.author);
        List<BSPP.Book> result = new ArrayList<>();
        for (Book book : dao.search(vm)) {
            result.add(new BSPP.Book(book.id, book.title,
                    (book.authorFirstName + " " + book.authorLastName).trim(), book.subjectName,
                    book.isbn, book.pageCount, book.price.doubleValue(), book.stockQuantity));
        }
        return result;
    }

    private static class Session {
        final String adresse;
        int clientId;
        Session(String adresse) { this.adresse = adresse; }
    }

    private static BSPP.Response traiter(BSPP.Request request, BookDAO dao, AchatService achat, Session session) {
        try {
            System.out.println("Requête " + request.command + " de " + session.adresse
                    + " sur " + Thread.currentThread().getName());
            if (request.command == null) throw new IOException("Commande absente");
            switch (request.command) {
                case CLIENT:
                    if (!(request.data instanceof BSPP.ClientData)) break;
                    BSPP.ClientData client = (BSPP.ClientData) request.data;
                    if (client.lastName == null || client.lastName.isBlank() || client.firstName == null || client.firstName.isBlank()) break;
                    if (session.clientId != 0) return BSPP.errorResponse(request.command, "Un client est déjà sélectionné.");
                    int id = achat.client(client.lastName.trim(), client.firstName.trim(),
                            client.email == null ? null : client.email.trim(), client.newClient);
                    if (id < 0) return BSPP.errorResponse(request.command, "Client introuvable.");
                    if (!clientsActifs.add(id)) return BSPP.errorResponse(request.command, "Ce client est déjà pris en charge.");
                    try { achat.annuler(id); }
                    catch (Exception e) { clientsActifs.remove(id); throw e; }
                    session.clientId = id;
                    return BSPP.clientResponse(id);
                case SELECT_BOOK:
                    if (request.data instanceof BSPP.BookCriteria)
                        return BSPP.booksResponse(request.command, rechercher(dao, (BSPP.BookCriteria) request.data));
                    break;
                case ADD_CADDY_ITEM:
                case DEL_CADDY_ITEM:
                    if (!(request.data instanceof BSPP.CaddyItemData) || session.clientId == 0) break;
                    BSPP.CaddyItemData item = (BSPP.CaddyItemData) request.data;
                    if (item.bookId <= 0 || item.quantity <= 0) break;
                    boolean ok = request.command == BSPP.Command.ADD_CADDY_ITEM
                            ? achat.ajouter(session.clientId, item.bookId, item.quantity)
                            : achat.retirer(session.clientId, item.bookId, item.quantity);
                    return BSPP.booleanResponse(request.command, ok, "Stock insuffisant ou article invalide.");
                case CANCEL_CADDY:
                case PAY_CADDY:
                    if (!(request.data instanceof BSPP.ClientIdData) || session.clientId == 0
                            || ((BSPP.ClientIdData) request.data).clientId != session.clientId) break;
                    boolean success = request.command == BSPP.Command.CANCEL_CADDY
                            ? achat.annuler(session.clientId) : achat.payer(session.clientId);
                    if (success) {
                        clientsActifs.remove(session.clientId);
                        session.clientId = 0;
                    }
                    return BSPP.booleanResponse(request.command, success, "Panier introuvable ou vide.");
            }
            return BSPP.errorResponse(request.command, "Requête invalide ou client non sélectionné.");
        } catch (Exception e) {
            System.err.println("Erreur de traitement : " + e.getMessage());
            return BSPP.errorResponse(request.command, "Erreur lors du traitement de la requête.");
        }
    }
}
