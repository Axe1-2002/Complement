package com.hepl.axal.client.mail;

import java.io.File;

record MailAttachment(String fileName, File cachedFile) {
    @Override
    public String toString() {
        return fileName;
    }
}
