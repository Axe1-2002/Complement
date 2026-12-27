package com.hepl.axal.server;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAKey;
import java.util.Arrays;
import java.util.Properties;

final class BSPPSServerCredentials {
    final PrivateKey serverPrivateKey;
    final PublicKey clientPublicKey;

    private BSPPSServerCredentials(PrivateKey serverPrivateKey, PublicKey clientPublicKey) {
        this.serverPrivateKey = serverPrivateKey;
        this.clientPublicKey = clientPublicKey;
    }

    static BSPPSServerCredentials load(Properties config) throws Exception {
        String path = requiredProperty(config, "BSPPS_SERVER_KEYSTORE");
        String alias = config.getProperty("BSPPS_SERVER_KEY_ALIAS", "server").trim();
        if (alias.isEmpty()) throw new IOException("BSPPS_SERVER_KEY_ALIAS est vide.");
        char[] password = requiredEnvironment("BSPPS_SERVER_KEYSTORE_PASSWORD").toCharArray();
        PrivateKey privateKey;
        PublicKey serverPublicKey;
        try (InputStream input = Files.newInputStream(Path.of(path))) {
            KeyStore store = KeyStore.getInstance("PKCS12");
            store.load(input, password);
            Key key = store.getKey(alias, password);
            java.security.cert.Certificate entryCertificate = store.getCertificate(alias);
            if (!(entryCertificate instanceof X509Certificate)) {
                throw new IOException("Certificat serveur BSPPS X.509 absent.");
            }
            if (!(key instanceof PrivateKey)) {
                throw new IOException("La clé privée serveur BSPPS est absente.");
            }
            X509Certificate certificate = (X509Certificate) entryCertificate;
            certificate.checkValidity();
            privateKey = (PrivateKey) key;
            serverPublicKey = certificate.getPublicKey();
        } finally {
            Arrays.fill(password, '\0');
        }

        X509Certificate clientCertificate;
        try (InputStream input = Files.newInputStream(
                Path.of(requiredProperty(config, "BSPPS_CLIENT_CERTIFICATE")))) {
            java.security.cert.Certificate parsed = CertificateFactory.getInstance("X.509")
                    .generateCertificate(input);
            if (!(parsed instanceof X509Certificate)) {
                throw new IOException("Certificat client BSPPS X.509 invalide.");
            }
            clientCertificate = (X509Certificate) parsed;
        }
        clientCertificate.checkValidity();
        PublicKey clientPublicKey = clientCertificate.getPublicKey();
        requireRsaKey(privateKey, "clé privée serveur");
        requireRsaKey(serverPublicKey, "certificat serveur");
        requireRsaKey(clientPublicKey, "certificat client");
        verifyKeyPair(privateKey, serverPublicKey);
        return new BSPPSServerCredentials(privateKey, clientPublicKey);
    }

    private static String requiredProperty(Properties config, String name) throws IOException {
        String value = config.getProperty(name);
        if (value == null || value.isBlank()) {
            throw new IOException("La propriété " + name + " est obligatoire pour BSPPS.");
        }
        return value.trim();
    }

    private static String requiredEnvironment(String name) throws IOException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IOException("La variable d'environnement " + name + " est obligatoire.");
        }
        return value;
    }

    private static void requireRsaKey(PublicKey key, String description) throws IOException {
        if (!"RSA".equalsIgnoreCase(key.getAlgorithm())
                || !(key instanceof RSAKey)
                || ((RSAKey) key).getModulus().bitLength() < 2048) {
            throw new IOException("BSPPS exige une " + description + " RSA d'au moins 2048 bits.");
        }
    }

    private static void requireRsaKey(PrivateKey key, String description) throws IOException {
        if (!"RSA".equalsIgnoreCase(key.getAlgorithm()) || !(key instanceof RSAKey)
                || ((RSAKey) key).getModulus().bitLength() < 2048) {
            throw new IOException("BSPPS exige une " + description + " RSA d'au moins 2048 bits.");
        }
    }

    private static void verifyKeyPair(PrivateKey privateKey, PublicKey publicKey)
            throws GeneralSecurityException {
        byte[] challenge = "BSPPS server key pair check".getBytes(
                java.nio.charset.StandardCharsets.US_ASCII);
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        signature.update(challenge);
        byte[] proof = signature.sign();
        signature.initVerify(publicKey);
        signature.update(challenge);
        if (!signature.verify(proof)) {
            throw new InvalidKeyException(
                    "Le certificat serveur ne correspond pas à sa clé privée.");
        }
    }
}
