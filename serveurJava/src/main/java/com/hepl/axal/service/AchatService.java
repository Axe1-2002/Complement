package com.hepl.axal.service;

import com.hepl.axal.model.dao.CaddyDAO;
import com.hepl.axal.model.dao.CaddyItemDAO;
import com.hepl.axal.model.dao.ClientDAO;
import com.hepl.axal.model.entity.Caddy;
import com.hepl.axal.model.entity.CaddyItem;
import com.hepl.axal.model.entity.Client;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;


public final class AchatService {
    private final Connection connection;
    private final ClientDAO clients;
    private final CaddyDAO caddies;
    private final CaddyItemDAO items;

    public AchatService(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.clients = new ClientDAO(connection);
        this.caddies = new CaddyDAO(connection);
        this.items = new CaddyItemDAO(connection);
    }

    public int client(String nom, String prenom, boolean nouveau) throws SQLException {
        synchronized (connection) {
            Client client = clients.findByName(nom, prenom);
            if (client != null) return client.id;
            return nouveau ? clients.create(nom, prenom).id : -1;
        }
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
        return transaction(() -> {
            Caddy panier = caddies.findUnpaidForUpdate(client);
            return panier != null && caddies.pay(panier.id);
        });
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
