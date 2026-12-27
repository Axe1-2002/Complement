package com.hepl.axal.server;

import com.hepl.axal.model.dao.BookDAO;
import com.hepl.axal.model.dao.ClientDAO;
import com.hepl.axal.protocol.bspp.BSPP;
import com.hepl.axal.protocol.bspps.BSPPS;
import com.hepl.axal.service.AchatService;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Objects;

final class BSPPSRequestProcessor {
    private static final java.security.SecureRandom RANDOM = new java.security.SecureRandom();

    private final BookDAO books;
    private final AchatService purchases;
    private final ClientDAO clients;
    private final BSPPSServerCredentials credentials;
    private final Session session = new Session();
    private boolean closed;

    BSPPSRequestProcessor(BookDAO books, AchatService purchases, ClientDAO clients,
                          BSPPSServerCredentials credentials) {
        this.books = Objects.requireNonNull(books, "books");
        this.purchases = Objects.requireNonNull(purchases, "purchases");
        this.clients = Objects.requireNonNull(clients, "clients");
        this.credentials = Objects.requireNonNull(credentials, "credentials");
    }

    BSPPS.Response process(BSPPS.Request request) {
        if (request == null || request.command == null) {
            return BSPPS.errorResponse(BSPPS.Command.LOGIN, "Requête BSPPS invalide.");
        }
        try {
            switch (request.command) {
                case LOGIN:
                    return traiterLogin(request.data);
                case SELECT_BOOK:
                    if (session.clientId <= 0 || !(request.data instanceof BSPP.BookCriteria)) {
                        break;
                    }
                    return BSPPS.booksResponse(new ArrayList<>(ServeurAchat.rechercher(
                            books, (BSPP.BookCriteria) request.data)));
                case ADD_CADDY_ITEM:
                case DEL_CADDY_ITEM:
                    if (session.clientId <= 0 || session.sessionKey == null
                            || !(request.data instanceof BSPPS.EncryptedData)) {
                        break;
                    }
                    BSPPS.Command cartCommand = request.command;
                    BSPPS.CaddyItemData item = BSPPS.decodeCaddyItem(BSPPS.decrypt(
                            (BSPPS.EncryptedData) request.data, session.sessionKey, cartCommand));
                    boolean updated = cartCommand == BSPPS.Command.ADD_CADDY_ITEM
                            ? purchases.ajouter(session.clientId, item.bookId, item.quantity)
                            : purchases.retirer(session.clientId, item.bookId, item.quantity);
                    return BSPPS.booleanResponse(cartCommand, updated,
                            "Stock insuffisant ou article invalide.");
                case CANCEL_CADDY:
                    return traiterAnnulation(request.data);
                case PAY_CADDY:
                    return traiterPaiement(request.data);
                default:
                    break;
            }
            return reponseErreur(request.command, "Requête invalide ou client non authentifié.");
        } catch (Exception ex) {
            System.err.println("Erreur de traitement BSPPS (" + request.command + ") : "
                    + ex.getMessage());
            return reponseErreur(request.command, "Erreur lors du traitement de la requête.");
        }
    }

    void close() {
        if (closed) return;
        closed = true;
        session.clearChallenge();
        if (session.clientId <= 0) return;

        int clientId = session.clientId;
        try {
            purchases.annuler(clientId);
        } catch (Exception ex) {
            System.err.println("Annulation du panier BSPPS : " + ex.getMessage());
        } finally {
            ServeurAchat.clientsActifs.remove(clientId);
            session.clientId = 0;
            session.sessionKey = null;
        }
    }

    private BSPPS.Response traiterLogin(Object data)
            throws SQLException, GeneralSecurityException, IOException {
        if (session.clientId > 0) {
            return BSPPS.loginResult(false, "Une session client est déjà ouverte.", null);
        }
        if (data instanceof BSPPS.LoginIdentityData) {
            BSPPS.LoginIdentityData identity = (BSPPS.LoginIdentityData) data;
            String lastName = identity.lastName.trim();
            String firstName = identity.firstName.trim();
            if (lastName.isEmpty() || firstName.isEmpty()
                    || clients.findIdsByName(lastName, firstName).isEmpty()) {
                session.clearChallenge();
                return BSPPS.loginResult(false, "Client introuvable.", null);
            }
            session.lastName = lastName;
            session.firstName = firstName;
            session.salt = new byte[BSPPS.SALT_BYTES];
            RANDOM.nextBytes(session.salt);
            return BSPPS.loginChallenge(session.salt);
        }
        if (!(data instanceof BSPPS.LoginProofData) || session.salt == null) {
            session.clearChallenge();
            return BSPPS.loginResult(false, "Preuve d'authentification invalide.", null);
        }

        BSPPS.LoginProofData proof = (BSPPS.LoginProofData) data;
        byte[] salt = session.salt.clone();
        String lastName = session.lastName;
        String firstName = session.firstName;
        session.clearChallenge();
        int matchedClientId = 0;
        try {
            for (int candidateId : clients.findIdsByName(lastName, firstName)) {
                byte[] expected = BSPPS.clientNumberDigest(salt, candidateId);
                if (MessageDigest.isEqual(expected, proof.digest)) {
                    matchedClientId = candidateId;
                }
            }
        } finally {
            java.util.Arrays.fill(salt, (byte) 0);
        }
        if (matchedClientId == 0) {
            return BSPPS.loginResult(false, "Authentification refusée.", null);
        }

        SecretKey sessionKey = BSPPS.decryptSessionKey(
                proof.encryptedSessionKey, credentials.serverPrivateKey);
        if (!ServeurAchat.clientsActifs.add(matchedClientId)) {
            return BSPPS.loginResult(false, "Ce client est déjà connecté.", null);
        }
        try {
            purchases.annuler(matchedClientId);
        } catch (SQLException | RuntimeException ex) {
            ServeurAchat.clientsActifs.remove(matchedClientId);
            throw ex;
        }
        session.clientId = matchedClientId;
        session.sessionKey = sessionKey;
        return BSPPS.loginResult(true, null, sessionKey);
    }

    private BSPPS.Response traiterAnnulation(Object data)
            throws GeneralSecurityException, SQLException {
        if (session.clientId <= 0 || session.sessionKey == null
                || !(data instanceof BSPPS.SignedClientData)) {
            return reponseErreur(BSPPS.Command.CANCEL_CADDY, "Client non authentifié.");
        }
        BSPPS.SignedClientData signed = (BSPPS.SignedClientData) data;
        boolean valid = signed.clientId == session.clientId
                && BSPPS.verify(credentials.clientPublicKey, BSPPS.Command.CANCEL_CADDY,
                BSPPS.encodeClientId(signed.clientId), signed.signature);
        if (!valid) {
            return BSPPS.authenticatedBooleanResponse(BSPPS.Command.CANCEL_CADDY,
                    false, "Signature client invalide.", session.sessionKey);
        }
        boolean cancelled = purchases.annuler(session.clientId);
        BSPPS.Response response = BSPPS.authenticatedBooleanResponse(
                BSPPS.Command.CANCEL_CADDY, cancelled, "Panier introuvable.", session.sessionKey);
        if (cancelled) clearAuthenticatedSession();
        return response;
    }

    private BSPPS.Response traiterPaiement(Object data)
            throws GeneralSecurityException, IOException, SQLException {
        if (session.clientId <= 0 || session.sessionKey == null
                || !(data instanceof BSPPS.SignedEncryptedData)) {
            return reponseErreur(BSPPS.Command.PAY_CADDY, "Client non authentifié.");
        }
        BSPPS.SignedEncryptedData signed = (BSPPS.SignedEncryptedData) data;
        boolean validSignature = BSPPS.verify(credentials.clientPublicKey,
                BSPPS.Command.PAY_CADDY, BSPPS.signedEncryptedData(signed.encrypted),
                signed.signature);
        if (!validSignature) {
            return BSPPS.authenticatedBooleanResponse(BSPPS.Command.PAY_CADDY,
                    false, "Signature client invalide.", session.sessionKey);
        }
        BSPPS.PaymentData payment = BSPPS.decodePayment(BSPPS.decrypt(
                signed.encrypted, session.sessionKey, BSPPS.Command.PAY_CADDY));
        if (payment.clientId != session.clientId || !isVisaNumber(payment.cardNumber)
                || payment.cardName.isBlank()) {
            return BSPPS.authenticatedBooleanResponse(BSPPS.Command.PAY_CADDY,
                    false, "Données de paiement invalides.", session.sessionKey);
        }
        boolean paid = purchases.payer(session.clientId);
        BSPPS.Response response = BSPPS.authenticatedBooleanResponse(
                BSPPS.Command.PAY_CADDY, paid, "Panier introuvable ou vide.", session.sessionKey);
        if (paid) clearAuthenticatedSession();
        return response;
    }

    private BSPPS.Response reponseErreur(BSPPS.Command command, String error) {
        if (session.sessionKey != null && (command == BSPPS.Command.CANCEL_CADDY
                || command == BSPPS.Command.PAY_CADDY)) {
            return BSPPS.authenticatedBooleanResponse(command, false, error, session.sessionKey);
        }
        return BSPPS.errorResponse(command, error);
    }

    private void clearAuthenticatedSession() {
        ServeurAchat.clientsActifs.remove(session.clientId);
        session.clientId = 0;
        session.sessionKey = null;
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

    private static final class Session {
        private int clientId;
        private SecretKey sessionKey;
        private String lastName;
        private String firstName;
        private byte[] salt;

        private void clearChallenge() {
            if (salt != null) {
                java.util.Arrays.fill(salt, (byte) 0);
            }
            salt = null;
            lastName = null;
            firstName = null;
        }
    }
}
