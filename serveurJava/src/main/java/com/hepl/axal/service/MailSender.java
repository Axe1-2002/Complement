package com.hepl.axal.service;

import com.hepl.axal.model.dao.CaddyItemDAO;
import com.hepl.axal.model.entity.Caddy;
import com.hepl.axal.model.entity.Client;
import jakarta.activation.DataHandler;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;

/**
 * Envoi best-effort des emails du serveur (bienvenue, ticket de caisse).
 * Configuré via les propriétés smtp.host, smtp.port, smtp.user, smtp.password,
 * smtp.from et smtp.starttls. Si smtp.host est absent, l'envoi est désactivé.
 * Aucune exception n'est jamais propagée : un échec d'envoi ne fait jamais
 * échouer une inscription ou un paiement.
 */
public final class MailSender {
    private final boolean enabled;
    private final String host;
    private final int port;
    private final String user;
    private final String password;
    private final String from;
    private final boolean startTls;

    public MailSender(Properties config) {
        String hostValue = trimToNull(config.getProperty("smtp.host"));
        this.enabled = hostValue != null;
        this.host = hostValue;
        this.port = parsePort(config.getProperty("smtp.port"), 587);
        this.user = trimToNull(config.getProperty("smtp.user"));
        this.password = config.getProperty("smtp.password");
        String fromValue = trimToNull(config.getProperty("smtp.from"));
        this.from = fromValue != null ? fromValue : (this.user != null ? this.user : "librairie-axal@localhost");
        this.startTls = !"false".equalsIgnoreCase(trimToNull(config.getProperty("smtp.starttls")));
        if (!enabled) {
            System.out.println("Envoi des emails désactivé : propriété smtp.host absente.");
        }
    }

    public void envoyerBienvenue(Client client) {
        if (!enabled) return;
        if (client.email == null || client.email.isBlank()) {
            System.out.println("Email de bienvenue non envoyé : email absent pour le client " + client.id + ".");
            return;
        }
        String body = "Bonjour " + client.firstName + " " + client.lastName + ",\n\n"
                + "Bienvenue chez la Librairie Axal !\n"
                + "Votre compte client a été créé avec succès.\n\n"
                + "À bientôt !\n"
                + "L'équipe de la Librairie Axal";
        send(client.email, "Bienvenue chez la Librairie Axal", body, null, null);
    }

    public void envoyerTicket(Client client, Caddy caddy, List<CaddyItemDAO.TicketLine> lines) {
        if (!enabled) return;
        if (client.email == null || client.email.isBlank()) {
            System.out.println("Ticket de caisse non envoyé : email absent pour le client " + client.id + ".");
            return;
        }
        StringBuilder ticket = new StringBuilder();
        ticket.append("Ticket de caisse - Librairie Axal\n");
        ticket.append("Date : ").append(caddy.date).append('\n');
        ticket.append("Client n°").append(client.id).append(" : ")
                .append(client.firstName).append(' ').append(client.lastName).append('\n');
        ticket.append('\n');
        for (CaddyItemDAO.TicketLine line : lines) {
            ticket.append(line.title)
                    .append(" | Qté : ").append(line.quantity)
                    .append(" | Prix unit. : ").append(line.unitPrice)
                    .append(" | Sous-total : ").append(line.subtotal())
                    .append('\n');
        }
        ticket.append('\n');
        ticket.append("Total : ").append(caddy.amount).append('\n');
        String body = "Bonjour " + client.firstName + ",\n\n"
                + "Merci pour votre achat ! Veuillez trouver ci-joint le ticket de caisse "
                + "de votre panier n°" + caddy.id + ".\n\n"
                + "À bientôt !\n"
                + "L'équipe de la Librairie Axal";
        send(client.email, "Ticket de caisse - Librairie Axal", body,
                "ticket-caisse-" + caddy.id + ".txt",
                ticket.toString().getBytes(StandardCharsets.UTF_8));
    }

    private void send(String to, String subject, String body, String attachmentName, byte[] attachment) {
        try {
            Properties mailProps = new Properties();
            mailProps.setProperty("mail.smtp.host", host);
            mailProps.setProperty("mail.smtp.port", String.valueOf(port));
            mailProps.setProperty("mail.smtp.auth", String.valueOf(user != null));
            mailProps.setProperty("mail.smtp.starttls.enable", String.valueOf(startTls));
            Session session = user != null
                    ? Session.getInstance(mailProps, new Authenticator() {
                        @Override
                        protected PasswordAuthentication getPasswordAuthentication() {
                            return new PasswordAuthentication(user, password);
                        }
                    })
                    : Session.getInstance(mailProps);
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(to));
            message.setSubject(subject);
            if (attachmentName == null) {
                message.setText(body);
            } else {
                MimeBodyPart textPart = new MimeBodyPart();
                textPart.setText(body);
                MimeBodyPart filePart = new MimeBodyPart();
                filePart.setDataHandler(new DataHandler(
                        new ByteArrayDataSource(attachment, "text/plain")));
                filePart.setFileName(attachmentName);
                Multipart multipart = new MimeMultipart();
                multipart.addBodyPart(textPart);
                multipart.addBodyPart(filePart);
                message.setContent(multipart);
            }
            Transport.send(message);
            System.out.println("Email \"" + subject + "\" envoyé à " + to + ".");
        } catch (Exception e) {
            System.err.println("Envoi de l'email \"" + subject + "\" à " + to
                    + " impossible : " + e.getMessage());
        }
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static int parsePort(String value, int defaultPort) {
        if (value == null || value.isBlank()) return defaultPort;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultPort;
        }
    }
}
