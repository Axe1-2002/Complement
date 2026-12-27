package com.hepl.axal.client.mail;

record MailConfig(
        String incomingProtocol,
        String incomingHost,
        int incomingPort,
        boolean incomingSsl,
        String smtpHost,
        int smtpPort,
        boolean smtpSsl,
        boolean smtpStartTls,
        String username,
        String password,
        int pollSeconds) {

    MailConfig {
        if (incomingHost.isBlank() || smtpHost.isBlank() || username.isBlank()) {
            throw new IllegalArgumentException("Incoming server, SMTP server, and username are required.");
        }
        if (incomingPort < 1 || incomingPort > 65535
                || smtpPort < 1 || smtpPort > 65535 || pollSeconds < 10 || pollSeconds > 86400) {
            throw new IllegalArgumentException(
                    "Ports must be 1–65535 and polling must be between 10 seconds and 24 hours.");
        }
        if (smtpSsl && smtpStartTls) {
            throw new IllegalArgumentException("Choose SMTP SSL or STARTTLS, not both.");
        }
    }
}
