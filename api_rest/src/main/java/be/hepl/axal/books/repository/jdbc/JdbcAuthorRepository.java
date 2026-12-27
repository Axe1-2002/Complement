package be.hepl.axal.books.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import be.hepl.axal.books.config.Database;
import be.hepl.axal.books.entity.Author;
import be.hepl.axal.books.repository.AuthorRepository;

public class JdbcAuthorRepository implements AuthorRepository {
    private final Database database;

    public JdbcAuthorRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<Author> findAll() {
        String sql = "SELECT id, last_name, first_name, birth_date FROM authors ORDER BY id";

        Connection con = null;

        try {
            con = database.getConnection();

            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                List<Author> authors = new ArrayList<>();

                while (rs.next()) {
                    java.sql.Date dateSql = rs.getDate("birth_date");

                    LocalDate birthDate = dateSql == null
                            ? null
                            : dateSql.toLocalDate();
                    authors.add(new Author(rs.getInt("id"), rs.getString("last_name"), rs.getString("first_name"), birthDate));
                }

                return authors;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC sur findAll Author", e);
        } finally {
            database.releaseConnection(con);
        }
    }
}
