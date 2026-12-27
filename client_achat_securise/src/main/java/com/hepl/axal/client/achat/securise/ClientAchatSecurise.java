package com.hepl.axal.client.achat.securise;

import com.hepl.axal.protocol.bspp.BSPP;
import com.hepl.axal.protocol.bspps.BSPPS;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.EOFException;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class ClientAchatSecurise extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String DEFAULT_HOST = "alpha.azernet.xyz";
    private static final int DEFAULT_PORT = 5002;
    private static final int NETWORK_TIMEOUT_MS = 10000;

    private final String host;
    private final int port;
    private final PrivateKey clientPrivateKey;
    private final PublicKey serverPublicKey;
    private transient Socket socket;
    private transient java.io.ObjectInputStream input;
    private transient java.io.ObjectOutputStream output;
    private transient SecretKey sessionKey;
    private int clientId = -1;
    private boolean busy;
    private boolean closeRequested;

    private final LoginPanel loginPanel = new LoginPanel();
    private final BookSearchPanel bookSearchPanel = new BookSearchPanel();
    private final CartPanel cartPanel = new CartPanel();
    private final JLabel status = new JLabel("Déconnecté.");

    private ClientAchatSecurise(String host, int port, ClientCredentials credentials) {
        super("Client Achat sécurisé - BSPPS");
        this.host = host;
        this.port = port;
        this.clientPrivateKey = credentials.clientPrivateKey;
        this.serverPublicKey = credentials.serverPublicKey;
        buildUi();
        setSessionState(false);
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                closeRequested = true;
                closeWindow();
            }
        });

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JPanel shopping = new JPanel(new GridLayout(2, 1, 0, 8));
        shopping.add(bookSearchPanel);
        shopping.add(cartPanel);
        root.add(loginPanel, BorderLayout.NORTH);
        root.add(shopping, BorderLayout.CENTER);
        root.add(status, BorderLayout.SOUTH);
        setContentPane(root);

        loginPanel.onLogin(this::login);
        loginPanel.onCancel(this::cancelSession);
        bookSearchPanel.onSearch(this::searchBooks);
        bookSearchPanel.onAdd(this::addSelectedBook);
        cartPanel.onRemove(this::removeSelectedItem);
        cartPanel.onCancel(this::cancelSession);
        cartPanel.onPay(this::payCart);
    }

    private void setSessionState(boolean connected) {
        loginPanel.setConnected(connected);
        bookSearchPanel.setConnected(connected);
        cartPanel.setConnected(connected);
    }

    private void login() {
        String customerLastName = loginPanel.lastName();
        String customerFirstName = loginPanel.firstName();
        int requestedClientId;
        try {
            requestedClientId = Integer.parseInt(loginPanel.clientNumber());
            if (requestedClientId <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showError("Authentification", "Le numéro de client doit être un entier positif.");
            return;
        }
        if (customerLastName.isEmpty() || customerFirstName.isEmpty()) {
            showError("Authentification", "Le nom et le prénom sont obligatoires.");
            return;
        }

        runRequest("Authentification sécurisée...", () -> {
            openConnection();
            BSPPS.Response challenge = exchange(BSPPS.loginIdentity(
                    customerLastName, customerFirstName));
            ensureAccepted(challenge, "Client introuvable.");
            if (!(challenge.data instanceof BSPPS.LoginChallengeData)) {
                throw new IOException("Challenge de connexion invalide.");
            }

            byte[] salt = ((BSPPS.LoginChallengeData) challenge.data).salt;
            KeyGenerator generator = KeyGenerator.getInstance("AES");
            generator.init(BSPPS.SESSION_KEY_BYTES * 8);
            SecretKey key = generator.generateKey();
            byte[] digest = BSPPS.clientNumberDigest(salt, requestedClientId);
            byte[] encryptedKey = BSPPS.encryptSessionKey(key, serverPublicKey);
            BSPPS.Response result = exchange(BSPPS.loginProof(digest, encryptedKey));
            ensureAccepted(result, "Authentification refusée.");
            if (!BSPPS.verifyResponseHmac(result, key)) {
                throw new IOException("La réponse d'authentification n'est pas authentique.");
            }
            return new LoginResult(requestedClientId, key);
        }, result -> {
            clientId = result.clientId;
            sessionKey = result.sessionKey;
            loginPanel.setClientStatus("Client n°" + clientId + " connecté.");
            setSessionState(true);
            status.setText("Session sécurisée établie.");
        });
    }

    private void searchBooks() {
        BSPP.BookCriteria criteria;
        try {
            criteria = bookSearchPanel.criteria();
        } catch (java.text.ParseException ex) {
            showError("Recherche", "Encodez un prix maximum positif ou nul.");
            return;
        }
        runRequest("Recherche en cours...", () -> {
            BSPPS.Response response = exchange(BSPPS.selectBook(criteria));
            ensureAccepted(response, "La recherche a échoué.");
            if (!(response.data instanceof List<?>)) {
                throw new IOException("Réponse de recherche invalide.");
            }
            return booksFromResponse(response.data);
        }, result -> {
            bookSearchPanel.showBooks(result);
            status.setText(result.size() + " livre(s) trouvé(s).");
        });
    }

    private void addSelectedBook() {
        BSPP.Book selectedBook = bookSearchPanel.selectedBook();
        if (selectedBook == null) {
            showError("Panier", "Sélectionnez un livre.");
            return;
        }
        int requestedQuantity;
        try {
            requestedQuantity = bookSearchPanel.requestedQuantity();
        } catch (java.text.ParseException ex) {
            showError("Panier", "Encodez une quantité entière positive.");
            return;
        }
        runRequest("Ajout au panier...", () -> {
            BSPPS.EncryptedData encrypted = BSPPS.encrypt(
                    BSPPS.encodeCaddyItem(selectedBook.id, requestedQuantity),
                    sessionKey, BSPPS.Command.ADD_CADDY_ITEM);
            ensureAccepted(exchange(BSPPS.addCaddyItem(encrypted)),
                    "Le livre ne peut pas être ajouté au panier.");
            return null;
        }, ignored -> {
            cartPanel.add(selectedBook, requestedQuantity);
            status.setText("Article ajouté au panier.");
        });
    }

    private void removeSelectedItem() {
        int bookId = cartPanel.selectedBookId();
        if (bookId <= 0) {
            showError("Panier", "Sélectionnez un article.");
            return;
        }
        int requestedQuantity = cartPanel.selectedQuantity();
        if (requestedQuantity <= 0) return;
        runRequest("Modification du panier...", () -> {
            BSPPS.EncryptedData encrypted = BSPPS.encrypt(
                    BSPPS.encodeCaddyItem(bookId, requestedQuantity),
                    sessionKey, BSPPS.Command.DEL_CADDY_ITEM);
            ensureAccepted(exchange(BSPPS.delCaddyItem(encrypted)),
                    "L'article ne peut pas être retiré du panier.");
            return null;
        }, ignored -> {
            cartPanel.remove(bookId, requestedQuantity);
            status.setText("Panier mis à jour.");
        });
    }

    private void payCart() {
        if (cartPanel.isEmpty()) {
            showError("Paiement", "Le panier est vide.");
            return;
        }
        if (!confirm("Paiement", "Confirmer le paiement du panier ?")) return;

        JTextField cardName = new JTextField(20);
        JTextField cardNumber = new JTextField(20);
        JPanel details = new JPanel(new GridLayout(2, 2, 5, 5));
        details.add(new JLabel("Nom sur la carte :"));
        details.add(cardName);
        details.add(new JLabel("Numéro VISA :"));
        details.add(cardNumber);
        if (JOptionPane.showConfirmDialog(this, details, "Informations de paiement",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String name = cardName.getText().trim();
        String number = cardNumber.getText().trim();
        if (name.isEmpty() || !isVisaNumber(number)) {
            showError("Paiement", "Encodez un nom et un numéro VISA valide.");
            return;
        }

        runRequest("Paiement sécurisé en cours...", () -> {
            BSPPS.EncryptedData encrypted = BSPPS.encrypt(
                    BSPPS.encodePayment(clientId, number, name),
                    sessionKey, BSPPS.Command.PAY_CADDY);
            byte[] signature = BSPPS.sign(clientPrivateKey, BSPPS.Command.PAY_CADDY,
                    BSPPS.signedEncryptedData(encrypted));
            BSPPS.Response response = exchange(BSPPS.payCaddy(encrypted, signature));
            ensureAuthenticatedAccepted(response, "Le panier n'a pas pu être payé.");
            return null;
        }, ignored -> {
            resetSession();
            status.setText("Panier payé. Session sécurisée terminée.");
            if (!closeRequested) showMessage("Paiement", "Panier payé.");
        });
    }

    private static boolean isVisaNumber(String value) {
        String digits = value.replace(" ", "").replace("-", "");
        if (!digits.matches("4[0-9]{12,18}")) return false;
        int sum = 0;
        boolean doubleDigit = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int digit = digits.charAt(i) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) digit -= 9;
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }

    private void cancelSession() {
        if (clientId <= 0) {
            resetSession();
            return;
        }
        if (!cartPanel.isEmpty()
                && !confirm("Annuler", "Le panier sera annulé. Continuer ?")) return;

        runRequest("Annulation sécurisée...", () -> {
            byte[] signature = BSPPS.sign(clientPrivateKey, BSPPS.Command.CANCEL_CADDY,
                    BSPPS.encodeClientId(clientId));
            BSPPS.Response response = exchange(BSPPS.cancelCaddy(clientId, signature));
            ensureAuthenticatedAccepted(response, "Le panier n'a pas pu être annulé.");
            return null;
        }, ignored -> {
            resetSession();
            status.setText("Panier annulé. Session sécurisée terminée.");
        });
    }

    private void openConnection() throws IOException {
        closeConnection();
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), NETWORK_TIMEOUT_MS);
        socket.setSoTimeout(NETWORK_TIMEOUT_MS);
        output = new java.io.ObjectOutputStream(
                new java.io.BufferedOutputStream(socket.getOutputStream()));
        output.flush();
        input = BSPPS.filteredInput(new java.io.BufferedInputStream(socket.getInputStream()));
    }

    private synchronized BSPPS.Response exchange(BSPPS.Request request) throws IOException {
        if (socket == null || input == null || output == null) {
            throw new IOException("Aucune connexion au serveur Achat sécurisé.");
        }
        BSPPS.write(output, request);
        BSPPS.Response response = BSPPS.readResponse(input);
        if (response.command != request.command) {
            throw new IOException("La réponse ne correspond pas à la commande envoyée.");
        }
        return response;
    }

    private void closeConnection() {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // La fermeture est déjà en cours.
            }
        }
        socket = null;
        input = null;
        output = null;
        sessionKey = null;
    }

    private void resetSession() {
        closeConnection();
        clientId = -1;
        cartPanel.clear();
        bookSearchPanel.clear();
        loginPanel.clear();
        setSessionState(false);
    }

    private void closeWindow() {
        if (busy) {
            status.setText("Fermeture après la requête en cours...");
            return;
        }
        if (clientId > 0) {
            runRequest("Annulation avant fermeture...", () -> {
                byte[] signature = BSPPS.sign(clientPrivateKey, BSPPS.Command.CANCEL_CADDY,
                        BSPPS.encodeClientId(clientId));
                BSPPS.Response response = exchange(BSPPS.cancelCaddy(clientId, signature));
                ensureAuthenticatedAccepted(response, "Annulation impossible.");
                return null;
            }, ignored -> {
                resetSession();
                dispose();
            });
        } else {
            closeConnection();
            dispose();
        }
    }

    private <T> void runRequest(String message, RequestTask<T> task, Consumer<T> success) {
        if (busy) return;
        setBusy(true);
        status.setText(message);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.run();
            }

            @Override
            protected void done() {
                try {
                    success.accept(get());
                } catch (Exception ex) {
                    Throwable cause = ex instanceof ExecutionException ? ex.getCause() : ex;
                    if (!(cause instanceof ServerRefusal) || clientId <= 0 || closeRequested) {
                        resetSession();
                    }
                    status.setText(cause instanceof ServerRefusal
                            ? "Opération refusée par le serveur." : "Erreur de communication.");
                    if (!closeRequested) showError("Achat sécurisé", userMessage(cause));
                } finally {
                    setBusy(false);
                    if (closeRequested) closeWindow();
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        setSessionState(clientId > 0);
        loginPanel.setBusy(busy);
        bookSearchPanel.setBusy(busy);
        cartPanel.setBusy(busy);
    }

    private List<BSPP.Book> booksFromResponse(Object value) throws IOException {
        List<BSPP.Book> result = new ArrayList<>();
        for (Object item : (List<?>) value) {
            if (!(item instanceof BSPP.Book)) {
                throw new IOException("Réponse de livres invalide.");
            }
            result.add((BSPP.Book) item);
        }
        return result;
    }

    private void ensureAuthenticatedAccepted(BSPPS.Response response, String fallback)
            throws IOException, GeneralSecurityException {
        if (!BSPPS.verifyResponseHmac(response, sessionKey)) {
            throw new IOException("Le HMAC de la réponse est invalide.");
        }
        ensureAccepted(response, fallback);
    }

    private static void ensureAccepted(BSPPS.Response response, String fallback)
            throws IOException {
        if (!response.success || Boolean.FALSE.equals(response.data)) {
            throw new ServerRefusal(response.error == null || response.error.isEmpty()
                    ? fallback : response.error);
        }
    }

    private static String userMessage(Throwable exception) {
        Throwable cause = exception;
        while (cause.getCause() != null) cause = cause.getCause();
        if (cause instanceof SocketTimeoutException) {
            return "Délai dépassé avec le serveur.";
        }
        if (cause instanceof EOFException) {
            return "Le serveur a fermé la connexion.";
        }
        return cause.getMessage() == null ? "Erreur inconnue." : cause.getMessage();
    }

    private boolean confirm(String title, String message) {
        return JOptionPane.showConfirmDialog(this, message, title,
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void showMessage(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private static final class LoginResult {
        final int clientId;
        final SecretKey sessionKey;

        LoginResult(int clientId, SecretKey sessionKey) {
            this.clientId = clientId;
            this.sessionKey = sessionKey;
        }
    }

    private static final class ServerRefusal extends IOException {
        private static final long serialVersionUID = 1L;

        ServerRefusal(String message) {
            super(message);
        }
    }

    @FunctionalInterface
    private interface RequestTask<T> {
        T run() throws Exception;
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = DEFAULT_PORT;
        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
                if (port < 1 || port > 65535) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                System.err.println("Port invalide : " + args[1]);
                System.exit(1);
            }
        }
        int serverPort = port;
        try {
            ClientCredentials credentials = ClientCredentials.load();
            SwingUtilities.invokeLater(() -> {
                ClientAchatSecurise client = new ClientAchatSecurise(
                        host, serverPort, credentials);
                client.setVisible(true);
            });
        } catch (Exception ex) {
            System.err.println("Configuration BSPPS invalide : " + ex.getMessage());
            System.exit(1);
        }
    }
}
