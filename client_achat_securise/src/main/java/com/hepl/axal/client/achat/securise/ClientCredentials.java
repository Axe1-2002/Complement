package com.hepl.axal.client.achat.securise;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Key;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAKey;

final class ClientCredentials {
    final PrivateKey clientPrivateKey;
    final PublicKey serverPublicKey;

    private ClientCredentials(PrivateKey clientPrivateKey, PublicKey serverPublicKey) {
        this.clientPrivateKey = clientPrivateKey;
        this.serverPublicKey = serverPublicKey;
    }

    static ClientCredentials load() throws Exception {
        String keystorePath = optionalEnvironment("BSPPS_CLIENT_KEYSTORE",
                Path.of("secrets", "client.p12").toString());
        String password = requiredEnvironment("BSPPS_CLIENT_KEYSTORE_PASSWORD");
        String alias = optionalEnvironment("BSPPS_CLIENT_KEY_ALIAS", "client");
        char[] passwordChars = password.toCharArray();
        PrivateKey privateKey;
        PublicKey clientPublicKey;
        try (InputStream input = Files.newInputStream(Path.of(keystorePath))) {
            KeyStore store = KeyStore.getInstance("PKCS12");
            store.load(input, passwordChars);
            Key key = store.getKey(alias, passwordChars);
            java.security.cert.Certificate storedCertificate = store.getCertificate(alias);
            if (!(key instanceof PrivateKey) || !(storedCertificate instanceof X509Certificate)) {
                throw new IOException("La clé privée ou le certificat client BSPPS est absent.");
            }
            X509Certificate clientCertificate = (X509Certificate) storedCertificate;
            clientCertificate.checkValidity();
            privateKey = (PrivateKey) key;
            clientPublicKey = clientCertificate.getPublicKey();
        } finally {
            java.util.Arrays.fill(passwordChars, '\0');
        }

        String certificatePath = optionalEnvironment("BSPPS_SERVER_CERTIFICATE",
                Path.of("secrets", "server.cer").toString());
        X509Certificate certificate;
        try (InputStream input = Files.newInputStream(Path.of(certificatePath))) {
            java.security.cert.Certificate parsed = CertificateFactory.getInstance("X.509")
                    .generateCertificate(input);
            if (!(parsed instanceof X509Certificate)) {
                throw new IOException("Le certificat serveur BSPPS X.509 est invalide.");
            }
            certificate = (X509Certificate) parsed;
        }
        certificate.checkValidity();
        PublicKey serverPublicKey = certificate.getPublicKey();
        requireRsaKey(privateKey, "clé privée client");
        requireRsaKey(clientPublicKey, "certificat client");
        requireRsaKey(serverPublicKey, "certificat serveur");
        verifyClientKeyPair(privateKey, clientPublicKey);
        return new ClientCredentials(privateKey, serverPublicKey);
    }

    private static void requireRsaKey(Key key, String description) throws IOException {
        if (!"RSA".equalsIgnoreCase(key.getAlgorithm()) || !(key instanceof RSAKey)
                || ((RSAKey) key).getModulus().bitLength() < 2048) {
            throw new IOException("BSPPS exige une " + description + " RSA d'au moins 2048 bits.");
        }
    }

    private static void verifyClientKeyPair(PrivateKey privateKey, PublicKey publicKey)
            throws Exception {
        byte[] challenge = "BSPPS client key pair check".getBytes(
                java.nio.charset.StandardCharsets.US_ASCII);
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        signature.update(challenge);
        byte[] proof = signature.sign();
        signature.initVerify(publicKey);
        signature.update(challenge);
        if (!signature.verify(proof)) {
            throw new IOException("Le certificat client ne correspond pas à sa clé privée.");
        }
    }

    private static String requiredEnvironment(String name) throws IOException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IOException("La variable d'environnement " + name + " est obligatoire.");
        }
        return value;
    }

    private static String optionalEnvironment(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
