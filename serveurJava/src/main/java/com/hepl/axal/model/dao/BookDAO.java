package com.hepl.axal.model.dao;

import com.hepl.axal.model.entity.Book;
import com.hepl.axal.model.viewmodel.BookSearchVM;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


public final class BookDAO {
    private final Connection connection;

    public BookDAO(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection");
    }

    public Book findById(int id) throws SQLException {
        List<Book> result = search(new BookSearchVM(id, null, null, null, null, null, null));
        return result.isEmpty() ? null : result.get(0);
    }

    public int create(Book book) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "INSERT INTO books(author_id,subject_id,title,isbn,page_count,stock_quantity,price,publish_year) VALUES (?,?,?,?,?,?,?,?)",
                    java.sql.Statement.RETURN_GENERATED_KEYS)) {
                bind(s, book);
                s.executeUpdate();
                try (ResultSet keys = s.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Identifiant du livre absent");
                    return keys.getInt(1);
                }
            }
        }
    }

    public boolean update(Book book) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement(
                    "UPDATE books SET author_id=?,subject_id=?,title=?,isbn=?,page_count=?,stock_quantity=?,price=?,publish_year=? WHERE id=?")) {
                bind(s, book); s.setInt(9, book.id);
                return s.executeUpdate() == 1;
            }
        }
    }

    public boolean delete(int id) throws SQLException {
        synchronized (connection) {
            try (PreparedStatement s = connection.prepareStatement("DELETE FROM books WHERE id=?")) {
                s.setInt(1, id); return s.executeUpdate() == 1;
            }
        }
    }

    private void bind(PreparedStatement s, Book book) throws SQLException {
        s.setInt(1, book.authorId); s.setInt(2, book.subjectId);
        s.setString(3, book.title); s.setString(4, book.isbn);
        s.setInt(5, book.pageCount); s.setInt(6, book.stockQuantity);
        s.setBigDecimal(7, book.price); s.setInt(8, book.publishYear);
    }

    public List<Book> search(BookSearchVM criteria) throws SQLException {
        Objects.requireNonNull(criteria, "criteria");
        return search(criteria, criteria.authorText);
    }

    private List<Book> search(BookSearchVM criteria, String author) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT b.id, b.author_id, b.subject_id, b.title, b.isbn, "
                + "b.page_count, b.stock_quantity, b.price, b.publish_year, "
                + "a.last_name, a.first_name, s.name FROM books b "
                + "JOIN authors a ON a.id = b.author_id JOIN subjects s ON s.id = b.subject_id WHERE 1=1");
        List<Object> parameters = new ArrayList<>();
        if (criteria.id != null) {
            sql.append(" AND b.id = ?");
            parameters.add(criteria.id);
        }
        addLike(sql, parameters, "b.title", criteria.title);
        addLike(sql, parameters, "a.last_name", criteria.authorLastName);
        addLike(sql, parameters, "a.first_name", criteria.authorFirstName);
        addLike(sql, parameters, "s.name", criteria.subjectName);
        if (author != null && !author.isBlank()) {
            sql.append(" AND (CONCAT(a.first_name, ' ', a.last_name) LIKE ? OR CONCAT(a.last_name, ' ', a.first_name) LIKE ?)");
            parameters.add("%" + author + "%");
            parameters.add("%" + author + "%");
        }
        if (criteria.maximumPrice != null) {
            sql.append(" AND b.price <= ?");
            parameters.add(criteria.maximumPrice);
        }
        sql.append(" ORDER BY b.id");
        List<Book> result = new ArrayList<>();
        synchronized (connection) {
            try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
                for (int i = 0; i < parameters.size(); i++) {
                    statement.setObject(i + 1, parameters.get(i));
                }
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        result.add(new Book(rows.getInt("id"), rows.getInt("author_id"),
                                rows.getInt("subject_id"), rows.getString("title"), rows.getString("isbn"),
                                rows.getInt("page_count"), rows.getInt("stock_quantity"),
                                rows.getBigDecimal("price"), rows.getInt("publish_year"),
                                rows.getString("last_name"), rows.getString("first_name"), rows.getString("name")));
                    }
                }
            }
        }
        return result;
    }

    private static void addLike(StringBuilder sql, List<Object> parameters, String column, String value) {
        if (value != null && !value.isEmpty()) {
            sql.append(" AND ").append(column).append(" LIKE ?");
            parameters.add("%" + value + "%");
        }
    }
}
