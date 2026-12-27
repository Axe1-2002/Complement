package com.hepl.axal.model.dao;

import com.hepl.axal.model.entity.Subject;
import com.hepl.axal.model.viewmodel.SubjectSearchVM;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


public final class SubjectDAO {
    private final Connection connection;

    public SubjectDAO(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection");
    }


    public Subject create(Subject subject) throws SQLException {
        Objects.requireNonNull(subject, "subject");
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO subjects(name) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, subject.name);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Sujet non créé");
                }
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Identifiant du sujet absent");
                    }
                    return new Subject(keys.getInt(1), subject.name);
                }
            }
        }
    }


    public Subject findById(int id) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT id, name FROM subjects WHERE id = ?")) {
                statement.setInt(1, id);
                try (ResultSet rows = statement.executeQuery()) {
                    return rows.next() ? readSubject(rows) : null;
                }
            }
        }
    }


    public boolean update(Subject subject) throws SQLException {
        Objects.requireNonNull(subject, "subject");
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE subjects SET name = ? WHERE id = ?")) {
                statement.setString(1, subject.name);
                statement.setInt(2, subject.id);
                return statement.executeUpdate() == 1;
            }
        }
    }


    public boolean delete(int id) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM subjects WHERE id = ?")) {
                statement.setInt(1, id);
                return statement.executeUpdate() == 1;
            }
        }
    }

    public List<Subject> search(SubjectSearchVM criteria) throws SQLException {
        Objects.requireNonNull(criteria, "criteria");
        StringBuilder sql = new StringBuilder("SELECT id, name FROM subjects WHERE 1=1");
        List<Object> parameters = new ArrayList<>();
        if (criteria.id != null) {
            sql.append(" AND id = ?");
            parameters.add(criteria.id);
        }
        if (criteria.name != null && !criteria.name.isEmpty()) {
            sql.append(" AND name = ?");
            parameters.add(criteria.name);
        }
        sql.append(" ORDER BY id");
        List<Subject> result = new ArrayList<>();
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                for (int i = 0; i < parameters.size(); i++) {
                    statement.setObject(i + 1, parameters.get(i));
                }
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        result.add(readSubject(rows));
                    }
                }
            }
        }
        return result;
    }

    private static Subject readSubject(ResultSet rows) throws SQLException {
        return new Subject(rows.getInt("id"), rows.getString("name"));
    }
}
