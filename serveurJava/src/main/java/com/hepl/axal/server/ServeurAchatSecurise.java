package com.hepl.axal.server;

import com.hepl.axal.model.dao.BookDAO;
import com.hepl.axal.model.dao.ClientDAO;
import com.hepl.axal.service.AchatService;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.Semaphore;

final class ServeurAchatSecurise {
    private static final int MAX_CONNECTIONS = 100;

    private ServeurAchatSecurise() {
    }

    static void ecouter(ServerSocket server, BookDAO books, AchatService purchases,
                        ClientDAO clients, BSPPSServerCredentials credentials) {
        Semaphore places = new Semaphore(MAX_CONNECTIONS);
        while (!server.isClosed()) {
            try {
                Socket socket = server.accept();
                if (!places.tryAcquire()) {
                    socket.close();
                    continue;
                }
                Thread connection = new Thread(() -> {
                    try {
                        new BSPPSConnectionHandler(
                                socket, books, purchases, clients, credentials).run();
                    } finally {
                        places.release();
                    }
                }, "serveur-achat-bspps-client");
                connection.start();
            } catch (SocketException ex) {
                if (!server.isClosed()) {
                    System.err.println("Écoute BSPPS interrompue : " + ex.getMessage());
                }
                return;
            } catch (IOException ex) {
                System.err.println("Connexion BSPPS impossible : " + ex.getMessage());
            }
        }
    }
}
