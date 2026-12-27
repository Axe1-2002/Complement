package com.hepl.axal.service;

import com.hepl.axal.model.dao.CaddyDAO;
import com.hepl.axal.model.dao.CaddyItemDAO;
import com.hepl.axal.model.dao.ClientDAO;
import com.hepl.axal.model.entity.Caddy;
import com.hepl.axal.model.entity.CaddyItem;
import com.hepl.axal.model.entity.Client;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

public final class AchatService {
    private final Connection connection;
    private final ClientDAO clients;
    private final CaddyDAO caddies;
    private final CaddyItemDAO items;
    private final MailSender mailer;

    public AchatService(Connection connection, MailSender mailer) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.clients = new ClientDAO(connection);
        this.caddies = new CaddyDAO(connection);
        this.items = new CaddyItemDAO(connection);
        this.mailer = Objects.requireNonNull(mailer, "mailer");
    }

    public int client(String nom, String prenom, String email, boolean nouveau) throws SQLException {
        Client created = null;
        synchronized (connection) {
            Client client = clients.findByName(nom, prenom);
            if (client != null) return client.id;
            if (!nouveau) return -1;
            created = clients.create(nom, prenom,
                    email == null || email.isBlank() ? null : email.trim());
        }
        mailer.envoyerBienvenue(created);
        return created.id;
    }

    public boolean ajouter(int client, int livre, int quantite) throws SQLException {
        return transaction(() -> {
            Caddy panier = caddies.findUnpaidForUpdate(client);
            if (!items.reserveStock(livre, quantite)) return false;
            int panierId = panier == null ? caddies.create(client) : panier.id;
            items.add(panierId, livre, quantite);
            caddies.updateAmount(panierId);
            return true;
        });
    }

    public boolean retirer(int client, int livre, int quantite) throws SQLException {
        return transaction(() -> {
            Caddy panier = caddies.findUnpaidForUpdate(client);
            if (panier == null) return false;
            CaddyItem item = items.findForUpdate(panier.id, livre);
            if (item == null || quantite > item.quantity) return false;
            if (quantite == item.quantity) items.delete(panier.id, livre);
            else items.updateQuantity(panier.id, livre, item.quantity - quantite);
            items.restoreStock(livre, quantite);
            caddies.updateAmount(panier.id);
            return true;
        });
    }

    public boolean annuler(int client) throws SQLException {
        return transaction(() -> {
            Caddy panier = caddies.findUnpaidForUpdate(client);
            if (panier == null) return true;
            items.restoreCaddyStock(panier.id);
            caddies.delete(panier.id);
            return true;
        });
    }

    public boolean payer(int client) throws SQLException {
        Caddy[] panierPaye = new Caddy[1];
        boolean paye = transaction(() -> {
            Caddy panier = caddies.findUnpaidForUpdate(client);
            if (panier == null || !caddies.pay(panier.id)) return false;
            panierPaye[0] = panier;
            return true;
        });
        if (paye && panierPaye[0] != null) envoyerTicket(client, panierPaye[0]);
        return paye;
    }

    private void envoyerTicket(int clientId, Caddy panier) {
        try {
            Client client = clients.findById(clientId);
            if (client == null) return;
            List<CaddyItemDAO.TicketLine> lines = items.findTicketLines(panier.id);
            mailer.envoyerTicket(client, panier, lines);
        } catch (Exception e) {
            System.err.println("Envoi du ticket de caisse impossible : " + e.getMessage());
        }
    }

    private interface Operation { boolean executer() throws SQLException; }

    private boolean transaction(Operation operation) throws SQLException {
        synchronized (connection) {
            connection.setAutoCommit(false);
            try {
                boolean resultat = operation.executer();
                if (resultat) connection.commit(); else connection.rollback();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }
}
