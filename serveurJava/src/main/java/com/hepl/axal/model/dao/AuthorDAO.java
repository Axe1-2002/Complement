package com.hepl.axal.model.dao;

import com.hepl.axal.model.entity.Author;
import com.hepl.axal.model.viewmodel.AuthorSearchVM;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


public final class AuthorDAO {
    private final Connection connection;

    public AuthorDAO(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection");
    }


    public Author create(Author author) throws SQLException {
        Objects.requireNonNull(author, "author");
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO authors(last_name, first_name, birth_date) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, author.lastName);
                statement.setString(2, author.firstName);
                statement.setDate(3, author.birthDate == null ? null : Date.valueOf(author.birthDate));
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Auteur non créé");
                }
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Identifiant de l'auteur absent");
                    }
                    return new Author(keys.getInt(1), author.lastName, author.firstName, author.birthDate);
                }
            }
        }
    }


    public Author findById(int id) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT id, last_name, first_name, birth_date FROM authors WHERE id = ?")) {
                statement.setInt(1, id);
                try (ResultSet rows = statement.executeQuery()) {
                    return rows.next() ? readAuthor(rows) : null;
                }
            }
        }
    }


    public boolean update(Author author) throws SQLException {
        Objects.requireNonNull(author, "author");
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE authors SET last_name = ?, first_name = ?, birth_date = ? WHERE id = ?")) {
                statement.setString(1, author.lastName);
                statement.setString(2, author.firstName);
                statement.setDate(3, author.birthDate == null ? null : Date.valueOf(author.birthDate));
                statement.setInt(4, author.id);
                return statement.executeUpdate() == 1;
            }
        }
    }


    public boolean delete(int id) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM authors WHERE id = ?")) {
                statement.setInt(1, id);
                return statement.executeUpdate() == 1;
            }
        }
    }

    public List<Author> search(AuthorSearchVM criteria) throws SQLException {
        Objects.requireNonNull(criteria, "criteria");
        StringBuilder sql = new StringBuilder("SELECT id, last_name, first_name, birth_date FROM authors WHERE 1=1");
        List<Object> parameters = new ArrayList<>();
        if (criteria.id != null) {
            sql.append(" AND id = ?");
            parameters.add(criteria.id);
        }
        if (criteria.lastName != null && !criteria.lastName.isEmpty()) {
            sql.append(" AND last_name LIKE ?");
            parameters.add("%" + criteria.lastName + "%");
        }
        if (criteria.firstName != null && !criteria.firstName.isEmpty()) {
            sql.append(" AND first_name LIKE ?");
            parameters.add("%" + criteria.firstName + "%");
        }
        sql.append(" ORDER BY id");
        List<Author> result = new ArrayList<>();
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                for (int i = 0; i < parameters.size(); i++) {
                    statement.setObject(i + 1, parameters.get(i));
                }
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        result.add(readAuthor(rows));
                    }
                }
            }
        }
        return result;
    }

    private static Author readAuthor(ResultSet rows) throws SQLException {
        Date birthDate = rows.getDate("birth_date");
        return new Author(rows.getInt("id"), rows.getString("last_name"), rows.getString("first_name"),
                birthDate == null ? null : birthDate.toLocalDate());
    }
}
