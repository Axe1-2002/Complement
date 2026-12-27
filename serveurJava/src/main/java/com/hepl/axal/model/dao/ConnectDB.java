package com.hepl.axal.model.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;


public final class ConnectDB implements AutoCloseable {
    private final Connection connection;

    public ConnectDB(Properties config) throws SQLException {
        connection = DriverManager.getConnection(config.getProperty("db.url"),
                config.getProperty("db.user"), config.getProperty("db.password"));
    }

    public Connection getConnection() { return connection; }

    @Override
    public void close() throws SQLException { connection.close(); }
}
