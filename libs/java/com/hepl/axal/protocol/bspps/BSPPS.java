package com.hepl.axal.protocol.bspps;

import com.hepl.axal.protocol.bspp.BSPP;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.MGF1ParameterSpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Objects;

public final class BSPPS {
    public static final int SESSION_KEY_BYTES = 32;
    public static final int SALT_BYTES = 32;
    private static final int GCM_NONCE_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final int MAX_FIELD_BYTES = 4096;
    private static final java.security.SecureRandom RANDOM = new java.security.SecureRandom();

    private BSPPS() {
    }

    public enum Command {
        LOGIN,
        SELECT_BOOK,
        ADD_CADDY_ITEM,
        DEL_CADDY_ITEM,
        CANCEL_CADDY,
        PAY_CADDY
    }

    public static Request loginIdentity(String lastName, String firstName) {
        return new Request(Command.LOGIN, new LoginIdentityData(lastName, firstName));
    }

    public static Request loginProof(byte[] digest, byte[] encryptedSessionKey) {
        return new Request(Command.LOGIN, new LoginProofData(digest, encryptedSessionKey));
    }

    public static Request selectBook(BSPP.BookCriteria criteria) {
        return new Request(Command.SELECT_BOOK, Objects.requireNonNull(criteria, "criteria"));
    }

    public static Request addCaddyItem(EncryptedData data) {
        return new Request(Command.ADD_CADDY_ITEM, Objects.requireNonNull(data, "data"));
    }

    public static Request delCaddyItem(EncryptedData data) {
        return new Request(Command.DEL_CADDY_ITEM, Objects.requireNonNull(data, "data"));
    }

    public static Request cancelCaddy(int clientId, byte[] signature) {
        return new Request(Command.CANCEL_CADDY, new SignedClientData(clientId, signature));
    }

    public static Request payCaddy(EncryptedData data, byte[] signature) {
        return new Request(Command.PAY_CADDY, new SignedEncryptedData(data, signature));
    }

    public static Response loginChallenge(byte[] salt) {
        return Response.success(Command.LOGIN, new LoginChallengeData(salt), null);
    }

    public static Response loginResult(boolean accepted, String error, SecretKey sessionKey) {
        Response response = accepted
                ? Response.success(Command.LOGIN, Boolean.TRUE, null)
                : Response.failure(Command.LOGIN, error, null);
        if (accepted) {
            return response.withHmac(createResponseHmac(Command.LOGIN, true, null, sessionKey));
        }
        return response;
    }

    public static Response booksResponse(ArrayList<BSPP.Book> books) {
        return Response.success(Command.SELECT_BOOK, books, null);
    }

    public static Response booleanResponse(Command command, boolean accepted, String error) {
        return accepted ? Response.success(command, Boolean.TRUE, null)
                : Response.failure(command, error, null);
    }

    public static Response authenticatedBooleanResponse(Command command, boolean accepted,
                                                         String error, SecretKey sessionKey) {
        String responseError = accepted ? null : nonEmpty(error, "Opération refusée.");
        return Response.successOrFailure(command, accepted, responseError,
                createResponseHmac(command, accepted, responseError, sessionKey));
    }

    public static Response errorResponse(Command command, String error) {
        return Response.failure(command, error, null);
    }

    public static void write(ObjectOutputStream output, Request request) throws IOException {
        Objects.requireNonNull(output, "output").writeObject(Objects.requireNonNull(request, "request"));
        output.flush();
        output.reset();
    }

    public static void write(ObjectOutputStream output, Response response) throws IOException {
        Objects.requireNonNull(output, "output").writeObject(Objects.requireNonNull(response, "response"));
        output.flush();
        output.reset();
    }

    public static Request readRequest(ObjectInputStream input) throws IOException {
        Object value = readObject(input);
        if (!(value instanceof Request)) {
            throw new InvalidClassException("Objet BSPPS invalide : requête attendue.");
        }
        return (Request) value;
    }

    public static Response readResponse(ObjectInputStream input) throws IOException {
        Object value = readObject(input);
        if (!(value instanceof Response)) {
            throw new InvalidClassException("Objet BSPPS invalide : réponse attendue.");
        }
        return (Response) value;
    }

    public static ObjectInputStream filteredInput(InputStream input) throws IOException {
        ObjectInputStream stream = new ObjectInputStream(input);
        stream.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                "maxdepth=24;maxrefs=20000;maxbytes=16777216;"
                        + "com.hepl.axal.protocol.bspps.BSPPS$*;"
                        + "com.hepl.axal.protocol.bspp.BSPP$*;java.base/*;!*"));
        return stream;
    }

    private static Object readObject(ObjectInputStream input) throws IOException {
        try {
            return Objects.requireNonNull(input, "input").readObject();
        } catch (ClassNotFoundException ex) {
            throw new InvalidClassException("Classe BSPPS inconnue : " + ex.getMessage());
        }
    }

    public static byte[] clientNumberDigest(byte[] salt, int clientId)
            throws GeneralSecurityException {
        if (salt == null || salt.length != SALT_BYTES || clientId <= 0) {
            throw new IllegalArgumentException("Sel ou numéro de client invalide.");
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update(salt);
        return digest.digest(Integer.toString(clientId).getBytes(StandardCharsets.UTF_8));
    }

    public static byte[] encryptSessionKey(SecretKey sessionKey, PublicKey serverKey)
            throws GeneralSecurityException {
        Objects.requireNonNull(sessionKey, "sessionKey");
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        cipher.init(Cipher.ENCRYPT_MODE, serverKey, oaepParameters());
        return cipher.doFinal(sessionKey.getEncoded());
    }

    public static SecretKey decryptSessionKey(byte[] encryptedSessionKey, PrivateKey serverKey)
            throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        cipher.init(Cipher.DECRYPT_MODE, serverKey, oaepParameters());
        byte[] key = cipher.doFinal(encryptedSessionKey);
        if (key.length != SESSION_KEY_BYTES) {
            Arrays.fill(key, (byte) 0);
            throw new GeneralSecurityException("Taille de clé de session invalide.");
        }
        return new SecretKeySpec(key, "AES");
    }

    private static OAEPParameterSpec oaepParameters() {
        return new OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256,
                PSource.PSpecified.DEFAULT);
    }

    public static EncryptedData encrypt(byte[] plaintext, SecretKey sessionKey, Command command)
            throws GeneralSecurityException {
        byte[] nonce = new byte[GCM_NONCE_BYTES];
        RANDOM.nextBytes(nonce);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, sessionKey, new GCMParameterSpec(GCM_TAG_BITS, nonce));
        cipher.updateAAD(command.name().getBytes(StandardCharsets.US_ASCII));
        return new EncryptedData(nonce, cipher.doFinal(plaintext));
    }

    public static byte[] decrypt(EncryptedData data, SecretKey sessionKey, Command command)
            throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, sessionKey,
                new GCMParameterSpec(GCM_TAG_BITS, data.nonce));
        cipher.updateAAD(command.name().getBytes(StandardCharsets.US_ASCII));
        return cipher.doFinal(data.ciphertext);
    }

    public static byte[] sign(PrivateKey key, Command command, byte[] payload)
            throws GeneralSecurityException {
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update(signatureInput(command, payload));
        return signature.sign();
    }

    public static boolean verify(PublicKey key, Command command, byte[] payload, byte[] signed)
            throws GeneralSecurityException {
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initVerify(key);
        signature.update(signatureInput(command, payload));
        return signature.verify(signed);
    }

    public static byte[] encodeClientId(int clientId) {
        if (clientId <= 0) throw new IllegalArgumentException("Numéro de client invalide.");
        return ByteBuffer.allocate(Integer.BYTES).putInt(clientId).array();
    }

    public static byte[] signedEncryptedData(EncryptedData data) {
        ByteBuffer buffer = ByteBuffer.allocate(Integer.BYTES + data.nonce.length
                + Integer.BYTES + data.ciphertext.length);
        buffer.putInt(data.nonce.length).put(data.nonce);
        buffer.putInt(data.ciphertext.length).put(data.ciphertext);
        return buffer.array();
    }

    private static byte[] signatureInput(Command command, byte[] payload) {
        byte[] commandBytes = command.name().getBytes(StandardCharsets.US_ASCII);
        ByteBuffer buffer = ByteBuffer.allocate(Integer.BYTES + commandBytes.length
                + Integer.BYTES + payload.length);
        return buffer.putInt(commandBytes.length).put(commandBytes)
                .putInt(payload.length).put(payload).array();
    }

    public static byte[] encodeCaddyItem(int bookId, int quantity) {
        if (bookId <= 0 || quantity <= 0) {
            throw new IllegalArgumentException("Livre ou quantité invalide.");
        }
        return ByteBuffer.allocate(2 * Integer.BYTES).putInt(bookId).putInt(quantity).array();
    }

    public static CaddyItemData decodeCaddyItem(byte[] encoded) throws IOException {
        if (encoded == null || encoded.length != 2 * Integer.BYTES) {
            throw new IOException("Article de panier invalide.");
        }
        ByteBuffer buffer = ByteBuffer.wrap(encoded);
        try {
            return new CaddyItemData(buffer.getInt(), buffer.getInt());
        } catch (IllegalArgumentException ex) {
            throw new IOException("Article de panier invalide.", ex);
        }
    }

    public static byte[] encodePayment(int clientId, String cardNumber, String cardName)
            throws IOException {
        if (clientId <= 0) throw new IllegalArgumentException("Numéro de client invalide.");
        byte[] number = required(cardNumber, "Numéro de carte").getBytes(StandardCharsets.UTF_8);
        byte[] name = required(cardName, "Nom sur la carte").getBytes(StandardCharsets.UTF_8);
        if (number.length > 32 || name.length > MAX_FIELD_BYTES) {
            throw new IllegalArgumentException("Données de carte trop longues.");
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(bytes)) {
            output.writeInt(clientId);
            output.writeInt(number.length);
            output.write(number);
            output.writeInt(name.length);
            output.write(name);
        }
        return bytes.toByteArray();
    }

    public static PaymentData decodePayment(byte[] encoded) throws IOException {
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(encoded))) {
            int clientId = input.readInt();
            String number = readString(input, 32);
            String name = readString(input, MAX_FIELD_BYTES);
            if (clientId <= 0 || number.isBlank() || name.isBlank() || input.read() != -1) {
                throw new IOException("Données de paiement invalides.");
            }
            return new PaymentData(clientId, number, name);
        } catch (EOFException ex) {
            throw new IOException("Données de paiement incomplètes.", ex);
        }
    }

    private static String readString(DataInputStream input, int maximumLength) throws IOException {
        int length = input.readInt();
        if (length <= 0 || length > maximumLength) {
            throw new IOException("Longueur de champ invalide.");
        }
        byte[] value = input.readNBytes(length);
        if (value.length != length) throw new EOFException();
        return new String(value, StandardCharsets.UTF_8);
    }

    public static byte[] responseHmac(Command command, boolean accepted, String error,
                                      SecretKey sessionKey) throws GeneralSecurityException {
        return createResponseHmac(command, accepted, error, sessionKey);
    }

    public static boolean verifyResponseHmac(Response response, SecretKey sessionKey)
            throws GeneralSecurityException {
        if (response.hmac == null) return false;
        byte[] expected = createResponseHmac(response.command, response.success,
                response.error, sessionKey);
        return MessageDigest.isEqual(expected, response.hmac);
    }

    private static byte[] createResponseHmac(Command command, boolean accepted, String error,
                                             SecretKey sessionKey) {
        Objects.requireNonNull(sessionKey, "sessionKey");
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream output = new DataOutputStream(bytes)) {
                output.writeUTF(command.name());
                output.writeBoolean(accepted);
                output.writeUTF(error == null ? "" : error);
            }
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(deriveHmacKey(sessionKey), "HmacSHA256"));
            return mac.doFinal(bytes.toByteArray());
        } catch (GeneralSecurityException | IOException ex) {
            throw new IllegalStateException("Impossible de calculer le HMAC.", ex);
        }
    }

    private static byte[] deriveHmacKey(SecretKey sessionKey) throws GeneralSecurityException {
        byte[] keyMaterial = sessionKey.getEncoded();
        if (keyMaterial == null || keyMaterial.length != SESSION_KEY_BYTES) {
            throw new GeneralSecurityException("Clé de session invalide.");
        }
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(new byte[32], "HmacSHA256"));
        byte[] pseudorandomKey = mac.doFinal(keyMaterial);
        mac.init(new SecretKeySpec(pseudorandomKey, "HmacSHA256"));
        mac.update("BSPPS response HMAC v1".getBytes(StandardCharsets.UTF_8));
        mac.update((byte) 1);
        return mac.doFinal();
    }

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " obligatoire.");
        return value;
    }

    private static String nonEmpty(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    public static final class Request implements Serializable {
        private static final long serialVersionUID = 1L;
        public final Command command;
        public final Serializable data;

        private Request(Command command, Serializable data) {
            this.command = Objects.requireNonNull(command, "command");
            this.data = Objects.requireNonNull(data, "data");
        }
    }

    public static final class Response implements Serializable {
        private static final long serialVersionUID = 1L;
        public final Command command;
        public final boolean success;
        public final Serializable data;
        public final String error;
        public final byte[] hmac;

        private Response(Command command, boolean success, Serializable data, String error,
                         byte[] hmac) {
            this.command = Objects.requireNonNull(command, "command");
            this.success = success;
            this.data = data;
            this.error = error;
            this.hmac = hmac == null ? null : hmac.clone();
        }

        private Response withHmac(byte[] responseHmac) {
            return new Response(command, success, data, error, responseHmac);
        }

        private static Response successOrFailure(Command command, boolean success, String error,
                                                 byte[] hmac) {
            return new Response(command, success, success ? Boolean.TRUE : null, error, hmac);
        }

        private static Response success(Command command, Serializable data, byte[] hmac) {
            return new Response(command, true, data, null, hmac);
        }

        private static Response failure(Command command, String error, byte[] hmac) {
            return new Response(command, false, null, nonEmpty(error, "Opération refusée."), hmac);
        }
    }

    public static final class LoginIdentityData implements Serializable {
        private static final long serialVersionUID = 1L;
        public final String lastName;
        public final String firstName;

        private LoginIdentityData(String lastName, String firstName) {
            this.lastName = required(lastName, "Nom");
            this.firstName = required(firstName, "Prénom");
        }
    }

    public static final class LoginChallengeData implements Serializable {
        private static final long serialVersionUID = 1L;
        public final byte[] salt;

        private LoginChallengeData(byte[] salt) {
            if (salt == null || salt.length != SALT_BYTES) throw new IllegalArgumentException("Sel invalide.");
            this.salt = salt.clone();
        }
    }

    public static final class LoginProofData implements Serializable {
        private static final long serialVersionUID = 1L;
        public final byte[] digest;
        public final byte[] encryptedSessionKey;

        private LoginProofData(byte[] digest, byte[] encryptedSessionKey) {
            if (digest == null || digest.length != 32 || encryptedSessionKey == null
                    || encryptedSessionKey.length < 128 || encryptedSessionKey.length > 1024) {
                throw new IllegalArgumentException("Preuve d'authentification invalide.");
            }
            this.digest = digest.clone();
            this.encryptedSessionKey = encryptedSessionKey.clone();
        }
    }

    public static final class EncryptedData implements Serializable {
        private static final long serialVersionUID = 1L;
        public final byte[] nonce;
        public final byte[] ciphertext;

        public EncryptedData(byte[] nonce, byte[] ciphertext) {
            if (nonce == null || nonce.length != GCM_NONCE_BYTES || ciphertext == null
                    || ciphertext.length < 16 || ciphertext.length > MAX_FIELD_BYTES * 8) {
                throw new IllegalArgumentException("Données chiffrées invalides.");
            }
            this.nonce = nonce.clone();
            this.ciphertext = ciphertext.clone();
        }
    }

    public static final class CaddyItemData {
        public final int bookId;
        public final int quantity;

        private CaddyItemData(int bookId, int quantity) {
            if (bookId <= 0 || quantity <= 0) throw new IllegalArgumentException("Article invalide.");
            this.bookId = bookId;
            this.quantity = quantity;
        }
    }

    public static final class PaymentData {
        public final int clientId;
        public final String cardNumber;
        public final String cardName;

        private PaymentData(int clientId, String cardNumber, String cardName) {
            this.clientId = clientId;
            this.cardNumber = cardNumber;
            this.cardName = cardName;
        }
    }

    public static final class SignedClientData implements Serializable {
        private static final long serialVersionUID = 1L;
        public final int clientId;
        public final byte[] signature;

        private SignedClientData(int clientId, byte[] signature) {
            if (clientId <= 0 || signature == null || signature.length < 128 || signature.length > 1024) {
                throw new IllegalArgumentException("Signature client invalide.");
            }
            this.clientId = clientId;
            this.signature = signature.clone();
        }
    }

    public static final class SignedEncryptedData implements Serializable {
        private static final long serialVersionUID = 1L;
        public final EncryptedData encrypted;
        public final byte[] signature;

        private SignedEncryptedData(EncryptedData encrypted, byte[] signature) {
            this.encrypted = Objects.requireNonNull(encrypted, "encrypted");
            if (signature == null || signature.length < 128 || signature.length > 1024) {
                throw new IllegalArgumentException("Signature client invalide.");
            }
            this.signature = signature.clone();
        }
    }
}
