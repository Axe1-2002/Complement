package be.hepl.axal.books.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import be.hepl.axal.books.config.Database;
import be.hepl.axal.books.entity.Subject;
import be.hepl.axal.books.repository.SubjectRepository;

public class JdbcSubjectRepository implements SubjectRepository {
    private final Database database;

    public JdbcSubjectRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<Subject> findAll() {
        String sql = "SELECT id, name FROM subjects ORDER BY id";

        Connection con = null;

        try {
            con = database.getConnection();

            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                List<Subject> subjects = new ArrayList<>();

                while (rs.next()) {
                    subjects.add(new Subject(rs.getInt("id"), rs.getString("name")));
                }

                return subjects;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC sur findAll Subjects", e);
        } finally {
            database.releaseConnection(con);
        }
    }
}
