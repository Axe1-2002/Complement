package com.hepl.axal.model.dao;

import com.hepl.axal.model.entity.CaddyItem;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;


public final class CaddyItemDAO {
    private final Connection connection;

    public CaddyItemDAO(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection");
    }


    public CaddyItem findForUpdate(int caddyId, int bookId) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "SELECT id, caddy_id, book_id, quantity FROM caddy_items WHERE caddy_id=? AND book_id=? FOR UPDATE")) {
                s.setInt(1, caddyId);
                s.setInt(2, bookId);
                try (ResultSet r = s.executeQuery()) {
                    return r.next() ? new CaddyItem(r.getInt("id"), r.getInt("caddy_id"),
                            r.getInt("book_id"), r.getInt("quantity")) : null;
                }
            }
        }
    }

    public void add(int caddyId, int bookId, int quantity) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "INSERT INTO caddy_items(caddy_id,book_id,quantity) VALUES (?,?,?) ON DUPLICATE KEY UPDATE quantity=quantity+VALUES(quantity)")) {
                s.setInt(1, caddyId);
                s.setInt(2, bookId);
                s.setInt(3, quantity);
                s.executeUpdate();
            }
        }
    }

    public void updateQuantity(int caddyId, int bookId, int quantity) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "UPDATE caddy_items SET quantity=? WHERE caddy_id=? AND book_id=?")) {
                s.setInt(1, quantity);
                s.setInt(2, caddyId);
                s.setInt(3, bookId);
                s.executeUpdate();
            }
        }
    }

    public void delete(int caddyId, int bookId) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "DELETE FROM caddy_items WHERE caddy_id=? AND book_id=?")) {
                s.setInt(1, caddyId);
                s.setInt(2, bookId);
                s.executeUpdate();
            }
        }
    }

    public boolean reserveStock(int bookId, int quantity) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "UPDATE books SET stock_quantity=stock_quantity-? WHERE id=? AND stock_quantity>=?")) {
                s.setInt(1, quantity);
                s.setInt(2, bookId);
                s.setInt(3, quantity);
                return s.executeUpdate() != 0;
            }
        }
    }

    public void restoreStock(int bookId, int quantity) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "UPDATE books SET stock_quantity=stock_quantity+? WHERE id=?")) {
                s.setInt(1, quantity);
                s.setInt(2, bookId);
                s.executeUpdate();
            }
        }
    }

    public void restoreCaddyStock(int caddyId) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "UPDATE books b JOIN caddy_items i ON i.book_id=b.id SET b.stock_quantity=b.stock_quantity+i.quantity WHERE i.caddy_id=?")) {
                s.setInt(1, caddyId);
                s.executeUpdate();
            }
        }
    }
}
