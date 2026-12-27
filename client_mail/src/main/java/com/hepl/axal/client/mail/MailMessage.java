package com.hepl.axal.client.mail;

import java.util.Date;
import java.util.List;

record MailMessage(
        String from,
        String subject,
        Date sentDate,
        String body,
        String routeHeaders,
        List<MailAttachment> attachments) {
    MailMessage {
        attachments = List.copyOf(attachments);
    }

    @Override
    public String toString() {
        String date = sentDate == null ? "" : sentDate.toString() + " — ";
        return date + from + " — " + subject;
    }
}
