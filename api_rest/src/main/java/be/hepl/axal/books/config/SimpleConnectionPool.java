package be.hepl.axal.books.config;

import be.hepl.axal.books.util.Trace;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.LinkedList;

public class SimpleConnectionPool {
    private final LinkedList<Connection> connections = new LinkedList<>();

    public SimpleConnectionPool(AppConfig config) throws SQLException {
        Trace.log("JDBC", "Creation du pool de "
                + config.getDbConnectionPoolSize() + " connexion(s)");

        for (int i = 0; i < config.getDbConnectionPoolSize(); i++) {
            Connection con = DriverManager.getConnection(
                    config.getDbUrl(),
                    config.getDbUser(),
                    config.getDbPassword()
            );
            connections.add(con);
        }
    }

    public synchronized Connection getConnection() throws InterruptedException {
        while (connections.isEmpty()) {
            wait();
        }

        Connection con = connections.removeFirst();
        Trace.log("JDBC", "Connexion empruntee au pool -> "
                + connections.size() + " disponible(s)");
        return con;
    }

    public synchronized void releaseConnection(Connection con) {
        if (con == null) {
            return;
        }

        connections.addLast(con);
        Trace.log("JDBC", "Connexion rendue au pool -> "
                + connections.size() + " disponible(s)");
        notify();
    }

    public synchronized void close() {
        while (!connections.isEmpty()) {
            Connection con = connections.removeFirst();
            try {
                con.close();
            } catch (SQLException e) {
                System.err.println("Erreur lors de la fermeture d'une connexion JDBC : "
                        + e.getMessage());
            }
        }
    }
}
