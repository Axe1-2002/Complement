package be.hepl.axal.books.service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

import be.hepl.axal.books.config.AppConfig;
import be.hepl.axal.books.entity.Book;
import be.hepl.axal.books.entity.Caddy;
import be.hepl.axal.books.entity.CaddyItem;
import be.hepl.axal.books.entity.Client;
import be.hepl.axal.books.util.Trace;
import jakarta.activation.DataHandler;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;

/**
 * Envoi best-effort des e-mails du serveur : e-mail de bienvenue à
 * l'inscription et ticket de caisse (.txt en pièce jointe) après un achat.
 * Toute erreur SMTP est journalisée sans faire échouer la requête HTTP :
 * l'inscription et l'achat réussissent même si le SMTP est éteint ou non
 * configuré (smtp.host absent ou égal à CHANGE_ME).
 */
public class MailSender {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String host;
    private final int port;
    private final String user;
    private final String password;
    private final String from;
    private final boolean startTls;
    private final boolean enabled;

    public MailSender(AppConfig config) {
        this.host = config.getSmtpHost();
        this.port = config.getSmtpPort();
        this.user = config.getSmtpUser();
        this.password = config.getSmtpPassword();
        this.from = config.getSmtpFrom();
        this.startTls = config.getSmtpStartTls();
        this.enabled = !isBlank(host) && !"CHANGE_ME".equalsIgnoreCase(host);
        if (!enabled) {
            Trace.log("MAIL", "SMTP non configuré (smtp.host absent ou CHANGE_ME) : "
                    + "envoi des e-mails désactivé");
        }
    }

    /** E-mail de bienvenue envoyé après une inscription (best-effort). */
    public void sendWelcomeEmail(Client client) {
        if (!enabled) {
            return;
        }
        if (isBlank(client.getEmail())) {
            Trace.log("MAIL", "Client " + client.getFirstName() + " " + client.getLastName()
                    + " sans e-mail : e-mail de bienvenue non envoyé");
            return;
        }
        String body = "Bonjour " + client.getFirstName() + " " + client.getLastName() + ",\n\n"
                + "Bienvenue chez la Librairie Axal !\n"
                + "Votre compte client n°" + client.getId() + " vient d'être créé.\n"
                + "À bientôt !\n";
        send(client.getEmail(), "Bienvenue chez la Librairie Axal", body, null, null);
    }

    /** Ticket de caisse (.txt en pièce jointe) envoyé après un achat (best-effort). */
    public void sendReceiptEmail(Client client, Caddy cart) {
        if (!enabled) {
            return;
        }
        if (isBlank(client.getEmail())) {
            Trace.log("MAIL", "Client n°" + client.getId()
                    + " sans e-mail : ticket de caisse non envoyé");
            return;
        }
        String attachmentName = "ticket-caisse-" + cart.getId() + ".txt";
        byte[] receipt = buildReceipt(client, cart).getBytes(StandardCharsets.UTF_8);
        String body = "Bonjour " + client.getFirstName() + " " + client.getLastName() + ",\n\n"
                + "Merci pour votre achat ! Vous trouverez votre ticket de caisse en pièce jointe ("
                + attachmentName + ").\n";
        send(client.getEmail(), "Ticket de caisse - Librairie Axal", body, attachmentName, receipt);
    }

    private String buildReceipt(Client client, Caddy cart) {
        StringBuilder sb = new StringBuilder();
        sb.append("LIBRAIRIE AXAL - Ticket de caisse\n");
        sb.append("=====================================\n");
        if (cart.getDate() != null) {
            sb.append("Date : ").append(cart.getDate().format(DATE_FORMAT)).append('\n');
        }
        sb.append("Client n°").append(client.getId()).append(" : ")
                .append(client.getFirstName()).append(' ').append(client.getLastName()).append('\n');
        sb.append("-------------------------------------\n");
        for (CaddyItem item : cart.getItems()) {
            Book book = item.getBook();
            BigDecimal subtotal = book.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            sb.append(book.getTitle()).append('\n')
                    .append("  ").append(item.getQuantity()).append(" x ")
                    .append(book.getPrice()).append(" € = ").append(subtotal).append(" €\n");
        }
        sb.append("-------------------------------------\n");
        sb.append("TOTAL : ").append(cart.getAmount()).append(" €\n");
        return sb.toString();
    }

    private void send(String to, String subject, String body, String attachmentName, byte[] attachment) {
        try {
            Properties props = new Properties();
            props.put("mail.smtp.host", host);
            props.put("mail.smtp.port", String.valueOf(port));
            props.put("mail.smtp.starttls.enable", String.valueOf(startTls));
            boolean auth = !isBlank(user);
            props.put("mail.smtp.auth", String.valueOf(auth));

            Session session;
            if (auth) {
                session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(user, password);
                    }
                });
            } else {
                session = Session.getInstance(props);
            }

            String fromAddress = !isBlank(from) ? from : user;
            if (isBlank(fromAddress)) {
                Trace.log("MAIL", "Expéditeur inconnu (smtp.from et smtp.user absents) : "
                        + "e-mail non envoyé");
                return;
            }

            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromAddress));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            message.setSubject(subject, "UTF-8");

            if (attachment == null) {
                message.setText(body, "UTF-8");
            } else {
                MimeBodyPart textPart = new MimeBodyPart();
                textPart.setText(body, "UTF-8");

                MimeBodyPart filePart = new MimeBodyPart();
                filePart.setDataHandler(new DataHandler(
                        new ByteArrayDataSource(attachment, "text/plain")));
                filePart.setFileName(attachmentName);

                MimeMultipart multipart = new MimeMultipart();
                multipart.addBodyPart(textPart);
                multipart.addBodyPart(filePart);
                message.setContent(multipart);
            }

            Transport.send(message);
            Trace.log("MAIL", "E-mail envoyé à " + to + " : " + subject);
        } catch (Exception e) {
            // Best-effort : l'échec de l'e-mail ne doit jamais faire échouer la requête.
            Trace.log("MAIL", "Échec de l'envoi de l'e-mail à " + to + " (\"" + subject + "\") : " + e);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
