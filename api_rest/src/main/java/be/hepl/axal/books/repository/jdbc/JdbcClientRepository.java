package be.hepl.axal.books.repository.jdbc;

import be.hepl.axal.books.config.Database;
import be.hepl.axal.books.entity.Client;
import be.hepl.axal.books.repository.ClientRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public class JdbcClientRepository implements ClientRepository {
    private final Database database;

    public JdbcClientRepository(Database database) {
        this.database = database;
    }

    @Override
    public Client create(Client client) {
        String sql = "INSERT INTO clients (last_name, first_name, email) VALUES (?, ?, ?)";
        Connection con = null;
        try {
            con = database.getConnection();
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, client.getLastName());
                ps.setString(2, client.getFirstName());
                ps.setString(3, client.getEmail());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Numéro de client manquant");
                    }
                    client.setId(keys.getInt(1));
                    return client;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la création du client", e);
        } finally {
            database.releaseConnection(con);
        }
    }

    @Override
    public Optional<Client> findById(int id) {
        String sql = "SELECT id, last_name, first_name, email FROM clients WHERE id = ?";
        Connection con = null;
        try {
            con = database.getConnection();
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(new Client(rs.getInt("id"),
                            rs.getString("last_name"), rs.getString("first_name"),
                            rs.getString("email")));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la lecture du client", e);
        } finally {
            database.releaseConnection(con);
        }
    }
}
