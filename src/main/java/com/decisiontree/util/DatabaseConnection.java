package com.decisiontree.util;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Database connection utility using JNDI DataSource lookup.
 * Leverages Tomcat's built-in connection pooling.
 */
public class DatabaseConnection {
    
    private static final String DATASOURCE_NAME = "java:comp/env/jdbc/DecisionTreeDB";
    private static DataSource dataSource;
    
    static {
        try {
            Context initContext = new InitialContext();
            dataSource = (DataSource) initContext.lookup(DATASOURCE_NAME);
        } catch (NamingException e) {
            throw new RuntimeException("Failed to initialize DataSource: " + DATASOURCE_NAME, e);
        }
    }
    
    /**
     * Get a connection from the pool.
     * Caller is responsible for closing the connection.
     */
    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new SQLException("DataSource is not initialized");
        }
        return dataSource.getConnection();
    }
    
    /**
     * Safely close a connection, suppressing any exceptions.
     */
    public static void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                // Log but don't throw
                System.err.println("Error closing connection: " + e.getMessage());
            }
        }
    }
    
    /**
     * Safely close an AutoCloseable resource.
     */
    public static void closeQuietly(AutoCloseable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (Exception e) {
                System.err.println("Error closing resource: " + e.getMessage());
            }
        }
    }
}
