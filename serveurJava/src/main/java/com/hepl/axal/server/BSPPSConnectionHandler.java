package com.hepl.axal.server;

import com.hepl.axal.model.dao.BookDAO;
import com.hepl.axal.model.dao.ClientDAO;
import com.hepl.axal.protocol.bspps.BSPPS;
import com.hepl.axal.service.AchatService;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

final class BSPPSConnectionHandler implements Runnable {
    private final Socket socket;
    private final BookDAO books;
    private final AchatService purchases;
    private final ClientDAO clients;
    private final BSPPSServerCredentials credentials;

    BSPPSConnectionHandler(Socket socket, BookDAO books, AchatService purchases,
                           ClientDAO clients, BSPPSServerCredentials credentials) {
        this.socket = socket;
        this.books = books;
        this.purchases = purchases;
        this.clients = clients;
        this.credentials = credentials;
    }

    @Override
    public void run() {
        BSPPSRequestProcessor processor = new BSPPSRequestProcessor(
                books, purchases, clients, credentials);
        String remote = socket.getRemoteSocketAddress().toString();
        System.out.println("Client BSPPS connecté depuis " + remote);
        try (Socket client = socket;
             ObjectOutputStream output = new ObjectOutputStream(client.getOutputStream())) {
            output.flush();
            try (ObjectInputStream input = BSPPS.filteredInput(client.getInputStream())) {
                while (true) {
                    BSPPS.Request request = BSPPS.readRequest(input);
                    BSPPS.Response response = processor.process(request);
                    BSPPS.write(output, response);
                }
            }
        } catch (EOFException ignored) {
            // The client closed its connection normally.
        } catch (IOException ex) {
            System.err.println("Connexion BSPPS (" + remote + ") : " + ex.getMessage());
        } finally {
            processor.close();
            System.out.println("Client BSPPS déconnecté depuis " + remote);
        }
    }
}
