package be.hepl.axal.books.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import be.hepl.axal.books.config.Database;
import be.hepl.axal.books.dto.BookSearchCriteria;
import be.hepl.axal.books.entity.Author;
import be.hepl.axal.books.entity.Book;
import be.hepl.axal.books.entity.Subject;
import be.hepl.axal.books.repository.BookRepository;

public class JdbcBookRepository implements BookRepository {
    static final String SELECT_BOOKS = """
            SELECT
                b.id AS book_id,
                b.title,
                b.isbn,
                b.page_count,
                b.stock_quantity,
                b.price,
                b.publish_year,
                a.id AS author_id,
                a.last_name,
                a.first_name,
                a.birth_date,
                s.id AS subject_id,
                s.name AS subject_name
            FROM books b
            JOIN authors a ON a.id = b.author_id
            JOIN subjects s ON s.id = b.subject_id
        """;

    private final Database database;

    public JdbcBookRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<Book> findAll(BookSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder(SELECT_BOOKS);
        sql.append(" WHERE b.stock_quantity > 0");
        List<Object> parameters = new ArrayList<>();

        if (criteria != null) {
            if (criteria.getTitle() != null && !criteria.getTitle().isBlank()) {
                sql.append(" AND LOWER(b.title) LIKE LOWER(?)");
                parameters.add("%" + criteria.getTitle().trim() + "%");
            }
            if (criteria.getAuthorId() != null) {
                sql.append(" AND b.author_id = ?");
                parameters.add(criteria.getAuthorId());
            }
            if (criteria.getSubjectId() != null) {
                sql.append(" AND b.subject_id = ?");
                parameters.add(criteria.getSubjectId());
            }
            if (criteria.getMaxPrice() != null) {
                sql.append(" AND b.price <= ?");
                parameters.add(criteria.getMaxPrice());
            }
        }

        sql.append(" ORDER BY b.id");
        return queryBooks(sql.toString(), parameters);
    }

    @Override
    public Optional<Book> findById(int id) {
        List<Book> books = queryBooks(SELECT_BOOKS + " WHERE b.id = ?", List.of(id));
        return books.stream().findFirst();
    }

    private List<Book> queryBooks(String sql, List<Object> parameters) {
        Connection con = null;
        try {
            con = database.getConnection();
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                for (int i = 0; i < parameters.size(); i++) {
                    ps.setObject(i + 1, parameters.get(i));
                }

                try (ResultSet rs = ps.executeQuery()) {
                    List<Book> books = new ArrayList<>();
                    while (rs.next()) {
                        books.add(mapBook(rs));
                    }
                    return books;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la lecture des livres", e);
        } finally {
            database.releaseConnection(con);
        }
    }

    static Book mapBook(ResultSet rs) throws SQLException {
        Date birthDate = rs.getDate("birth_date");
        Author author = new Author(
                rs.getInt("author_id"),
                rs.getString("last_name"),
                rs.getString("first_name"),
                birthDate == null ? null : birthDate.toLocalDate()
        );
        Subject subject = new Subject(rs.getInt("subject_id"), rs.getString("subject_name"));

        return new Book(
                rs.getInt("book_id"),
                author,
                subject,
                rs.getString("title"),
                rs.getString("isbn"),
                rs.getInt("page_count"),
                rs.getInt("stock_quantity"),
                rs.getBigDecimal("price"),
                rs.getInt("publish_year")
        );
    }
}
