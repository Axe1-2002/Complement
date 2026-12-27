package com.hepl.axal.model.dao;

import com.hepl.axal.model.entity.Caddy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;


public final class CaddyDAO {
    private final Connection connection;

    public CaddyDAO(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection");
    }


    public Caddy findUnpaidForUpdate(int clientId) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "SELECT id, client_id, date, amount, payed FROM caddies WHERE client_id=? AND payed=0 ORDER BY id LIMIT 1 FOR UPDATE")) {
                s.setInt(1, clientId);
                try (ResultSet r = s.executeQuery()) {
                    return r.next() ? new Caddy(r.getInt("id"), r.getInt("client_id"),
                            r.getTimestamp("date").toLocalDateTime(), r.getBigDecimal("amount"),
                            r.getBoolean("payed")) : null;
                }
            }
        }
    }

    public int create(int clientId) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "INSERT INTO caddies(client_id) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                s.setInt(1, clientId);
                s.executeUpdate();
                try (ResultSet r = s.getGeneratedKeys()) {
                    if (!r.next()) throw new SQLException("Identifiant du panier absent");
                    return r.getInt(1);
                }
            }
        }
    }

    public void updateAmount(int caddyId) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "UPDATE caddies SET amount=(SELECT COALESCE(SUM(i.quantity*b.price),0) FROM caddy_items i JOIN books b ON b.id=i.book_id WHERE i.caddy_id=?) WHERE id=?")) {
                s.setInt(1, caddyId);
                s.setInt(2, caddyId);
                s.executeUpdate();
            }
        }
    }

    public void delete(int caddyId) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement("DELETE FROM caddies WHERE id=?")) {
                s.setInt(1, caddyId);
                s.executeUpdate();
            }
        }
    }

    public boolean pay(int caddyId) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "UPDATE caddies SET payed=1 WHERE id=? AND EXISTS (SELECT 1 FROM caddy_items WHERE caddy_id=?)")) {
                s.setInt(1, caddyId);
                s.setInt(2, caddyId);
                return s.executeUpdate() == 1;
            }
        }
    }
}
