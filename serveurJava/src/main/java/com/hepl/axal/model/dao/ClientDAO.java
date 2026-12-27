package com.hepl.axal.model.dao;

import com.hepl.axal.model.entity.Client;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ClientDAO {
    private final Connection connection;

    public ClientDAO(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection");
    }

    public Client findById(int id) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement("SELECT id,last_name,first_name,email FROM clients WHERE id=?")) {
                s.setInt(1, id);
                try (ResultSet r = s.executeQuery()) {
                    return r.next() ? new Client(r.getInt("id"), r.getString("last_name"), r.getString("first_name"), r.getString("email")) : null;
                }
            }
        }
    }

    public boolean update(Client client) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement("UPDATE clients SET last_name=?,first_name=?,email=? WHERE id=?")) {
                s.setString(1, client.lastName); s.setString(2, client.firstName); s.setString(3, client.email); s.setInt(4, client.id);
                return s.executeUpdate() == 1;
            }
        }
    }


    public boolean delete(int id) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement("DELETE FROM clients WHERE id=?")) {
                s.setInt(1, id); return s.executeUpdate() == 1;
            }
        }
    }

    public Client findByName(String lastName, String firstName) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "SELECT id, last_name, first_name, email FROM clients WHERE last_name=? AND first_name=? ORDER BY id LIMIT 1")) {
                s.setString(1, lastName);
                s.setString(2, firstName);
                try (ResultSet r = s.executeQuery()) {
                    return r.next() ? new Client(r.getInt("id"), r.getString("last_name"),
                            r.getString("first_name"), r.getString("email")) : null;
                }
            }
        }
    }

    public List<Integer> findIdsByName(String lastName, String firstName) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "SELECT id FROM clients WHERE last_name=? AND first_name=? ORDER BY id")) {
                s.setString(1, lastName);
                s.setString(2, firstName);
                try (ResultSet r = s.executeQuery()) {
                    while (r.next()) {
                        ids.add(r.getInt("id"));
                    }
                }
            }
        }
        return ids;
    }

    public Client create(String lastName, String firstName, String email) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "INSERT INTO clients(last_name, first_name, email) VALUES (?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                s.setString(1, lastName);
                s.setString(2, firstName);
                s.setString(3, email);
                s.executeUpdate();
                try (ResultSet r = s.getGeneratedKeys()) {
                    if (!r.next()) throw new SQLException("Identifiant du client absent");
                    return new Client(r.getInt(1), lastName, firstName, email);
                }
            }
        }
    }
}
