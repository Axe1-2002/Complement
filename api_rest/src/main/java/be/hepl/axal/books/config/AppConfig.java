package be.hepl.axal.books.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class AppConfig {
    private final Properties properties = new Properties();

    public AppConfig(String resourceName) {
        try (InputStream input = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream(resourceName)) {
            if (input == null) {
                throw new IllegalStateException("Fichier de configuration introuvable : "
                        + resourceName);
            }

            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire le fichier de configuration", e);
        }
    }

    public String getDbUrl() {
        return required("db.url");
    }

    public String getDbUser() {
        return required("db.user");
    }

    public String getDbPassword() {
        return required("db.password");
    }

    public int getDbConnectionPoolSize() {
        return positiveInt("db.connectionPoolSize");
    }

    public int getHttpPort() {
        return positiveInt("http.port");
    }

    public int getHttpThreadPoolSize() {
        return positiveInt("http.threadPoolSize");
    }

    // Propriétés SMTP optionnelles : si smtp.host est absent ou vide,
    // l'envoi des e-mails est désactivé (aucune exception au démarrage).

    public String getSmtpHost() {
        return optional("smtp.host");
    }

    public int getSmtpPort() {
        return optionalInt("smtp.port", 587);
    }

    public String getSmtpUser() {
        return optional("smtp.user");
    }

    public String getSmtpPassword() {
        return optional("smtp.password");
    }

    public String getSmtpFrom() {
        return optional("smtp.from");
    }

    public boolean getSmtpStartTls() {
        return optionalBoolean("smtp.starttls", true);
    }

    private String optional(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private int optionalInt(String key, int defaultValue) {
        String value = optional(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("La propriete " + key + " doit etre un entier", e);
        }
    }

    private boolean optionalBoolean(String key, boolean defaultValue) {
        String value = optional(key);
        if (value == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }

    private String required(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Propriete manquante : " + key);
        }
        return value.trim();
    }

    private int positiveInt(String key) {
        String value = required(key);
        try {
            int parsed = Integer.parseInt(value);
            if (parsed <= 0) {
                throw new IllegalStateException("La propriete " + key + " doit etre strictement positive");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalStateException("La propriete " + key + " doit etre un entier", e);
        }
    }
}
