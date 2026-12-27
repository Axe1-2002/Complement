package com.hepl.axal.client.mail;

import jakarta.mail.Address;
import jakarta.mail.Authenticator;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.activation.DataHandler;
import jakarta.activation.FileDataSource;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Properties;

final class MailService {
    private static final List<Path> cachedAttachmentFiles = new ArrayList<>();

    private MailService() {
    }

    static void send(MailConfig config, String to, String subject, String body, List<File> attachments)
            throws Exception {
        Properties properties = new Properties();
        properties.put("mail.smtp.host", config.smtpHost());
        properties.put("mail.smtp.port", Integer.toString(config.smtpPort()));
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.ssl.enable", Boolean.toString(config.smtpSsl()));
        properties.put("mail.smtp.starttls.enable", Boolean.toString(config.smtpStartTls()));
        properties.put("mail.smtp.starttls.required", Boolean.toString(config.smtpStartTls()));
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.timeout", "10000");
        Session session = session(properties, config);

        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(config.username()));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
        message.setSubject(subject, "UTF-8");
        message.setSentDate(new Date());

        MimeBodyPart textPart = new MimeBodyPart();
        textPart.setText(body, "UTF-8");
        if (attachments.isEmpty()) {
            message.setContent(body, "text/plain; charset=UTF-8");
        } else {
            Multipart multipart = new MimeMultipart();
            multipart.addBodyPart(textPart);
            for (File file : attachments) {
                if (!file.isFile() || !file.canRead()) {
                    throw new IllegalArgumentException("Attachment cannot be read: " + file.getAbsolutePath());
                }
                MimeBodyPart attachmentPart = new MimeBodyPart();
                attachmentPart.setDataHandler(new DataHandler(new FileDataSource(file)));
                attachmentPart.setFileName(file.getName());
                multipart.addBodyPart(attachmentPart);
            }
            message.setContent(multipart);
        }
        Transport.send(message);
    }

    static List<MailMessage> receive(MailConfig config) throws Exception {
        String protocol = config.incomingProtocol().equalsIgnoreCase("POP3")
                ? (config.incomingSsl() ? "pop3s" : "pop3")
                : (config.incomingSsl() ? "imaps" : "imap");
        Properties properties = new Properties();
        properties.put("mail." + protocol + ".host", config.incomingHost());
        properties.put("mail." + protocol + ".port", Integer.toString(config.incomingPort()));
        properties.put("mail." + protocol + ".connectiontimeout", "10000");
        properties.put("mail." + protocol + ".timeout", "10000");
        properties.put("mail." + protocol + ".ssl.enable", Boolean.toString(config.incomingSsl()));
        Session session = session(properties, config);

        try (Store store = session.getStore(protocol)) {
            store.connect(config.incomingHost(), config.incomingPort(), config.username(), config.password());
            try (Folder inbox = store.getFolder("INBOX")) {
                inbox.open(Folder.READ_ONLY);
                int count = inbox.getMessageCount();
                int first = Math.max(1, count - 49);
                Message[] messages = count == 0 ? new Message[0] : inbox.getMessages(first, count);
                List<MailMessage> result = new ArrayList<>(messages.length);
                List<Path> newCachedFiles = new ArrayList<>();
                try {
                    for (Message message : messages) {
                        result.add(toMailMessage(message, newCachedFiles));
                    }
                } catch (Exception exception) {
                    deleteFiles(newCachedFiles);
                    throw exception;
                }
                result.sort((left, right) -> {
                    Date leftDate = left.sentDate();
                    Date rightDate = right.sentDate();
                    if (leftDate == null) {
                        return rightDate == null ? 0 : 1;
                    }
                    return rightDate == null ? -1 : rightDate.compareTo(leftDate);
                });
                deleteFiles(cachedAttachmentFiles);
                cachedAttachmentFiles.clear();
                cachedAttachmentFiles.addAll(newCachedFiles);
                newCachedFiles.forEach(path -> path.toFile().deleteOnExit());
                return result;
            }
        }
    }

    private static Session session(Properties properties, MailConfig config) {
        return Session.getInstance(properties, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(config.username(), config.password());
            }
        });
    }

    private static MailMessage toMailMessage(Message message, List<Path> cachedFiles) throws Exception {
        Address[] addresses = message.getFrom();
        String from = addresses == null || addresses.length == 0 ? "(unknown sender)" : addresses[0].toString();
        Date sentDate = message.getSentDate();
        String subject = message.getSubject() == null ? "(no subject)" : message.getSubject();
        String route = String.join("\n\n", message.getHeader("Received") == null
                ? new String[0] : message.getHeader("Received"));
        String body = extractText(message);
        List<MailAttachment> attachments = new ArrayList<>();
        extractAttachments(message, attachments, cachedFiles);
        return new MailMessage(from, subject, sentDate, body, route, attachments);
    }

    private static void extractAttachments(Part part, List<MailAttachment> attachments, List<Path> cachedFiles)
            throws Exception {
        String fileName = part.getFileName();
        boolean isAttachment = Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())
                || (fileName != null && !fileName.isBlank());
        if (isAttachment) {
            if (fileName == null || fileName.isBlank()) {
                fileName = "attachment";
            }
            String safeName = new File(fileName).getName()
                    .replaceAll("[<>:\"/\\\\|?*\\p{Cntrl}]", "_")
                    .replaceAll("[. ]+$", "");
            if (safeName.isBlank()) {
                safeName = "attachment";
            }
            int extensionStart = safeName.lastIndexOf('.');
            String suffix = extensionStart > 0 && safeName.length() - extensionStart <= 17
                    ? safeName.substring(extensionStart) : ".bin";
            if (!suffix.matches("\\.[A-Za-z0-9._-]{1,16}")) {
                suffix = ".bin";
            }
            Path cachedFile = Files.createTempFile("mail-client-attachment-", suffix);
            try (InputStream input = part.getInputStream()) {
                Files.copy(input, cachedFile, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception exception) {
                Files.deleteIfExists(cachedFile);
                throw exception;
            }
            cachedFiles.add(cachedFile);
            attachments.add(new MailAttachment(safeName, cachedFile.toFile()));
            return;
        }
        if (part.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) part.getContent();
            for (int i = 0; i < multipart.getCount(); i++) {
                extractAttachments(multipart.getBodyPart(i), attachments, cachedFiles);
            }
        } else if (part.isMimeType("message/rfc822")) {
            Object content = part.getContent();
            if (content instanceof Part nestedMessage) {
                extractAttachments(nestedMessage, attachments, cachedFiles);
            }
        }
    }

    private static void deleteFiles(List<Path> files) {
        for (Path file : files) {
            try {
                Files.deleteIfExists(file);
            } catch (java.io.IOException exception) {
                System.err.println("Could not remove temporary mail attachment: " + exception.getMessage());
            }
        }
    }

    private static String extractText(Part part) throws Exception {
        if (part.isMimeType("text/plain") && !Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())) {
            Object content = part.getContent();
            return content instanceof String ? (String) content : "";
        }
        if (part.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) part.getContent();
            String htmlFallback = "";
            for (int i = 0; i < multipart.getCount(); i++) {
                Part child = multipart.getBodyPart(i);
                if (Part.ATTACHMENT.equalsIgnoreCase(child.getDisposition())) {
                    continue;
                }
                if (child.isMimeType("text/plain")) {
                    return extractText(child);
                }
                if (child.isMimeType("text/html")) {
                    htmlFallback = extractText(child).replaceAll("<[^>]*>", " ");
                } else if (child.isMimeType("multipart/*")) {
                    String nested = extractText(child);
                    if (!nested.isBlank()) {
                        return nested;
                    }
                }
            }
            return htmlFallback;
        }
        if (part.isMimeType("text/html") && !Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())) {
            Object content = part.getContent();
            return content instanceof String ? (String) content : "";
        }
        return "";
    }
}
