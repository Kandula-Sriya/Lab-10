package com.internlink.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Pooled JDBC access. Every service call borrows a connection, so many users can work at once.
 */
public final class Database {

    private static HikariDataSource dataSource;

    private Database() {
    }

    private static synchronized HikariDataSource dataSource() {
        if (dataSource == null || dataSource.isClosed()) {
            AppConfig cfg = AppConfig.get();
            HikariConfig hc = new HikariConfig();
            hc.setJdbcUrl(cfg.dbUrl());
            hc.setUsername(cfg.dbUser());
            hc.setPassword(cfg.dbPassword());
            hc.setMaximumPoolSize(cfg.poolSize());
            hc.setMinimumIdle(1);
            hc.setConnectionTimeout(6000);
            hc.setInitializationFailTimeout(-1); // do not fail at startup; report on first use instead
            hc.setPoolName("internlink-pool");
            dataSource = new HikariDataSource(hc);
        }
        return dataSource;
    }

    public static Connection getConnection() throws SQLException {
        return dataSource().getConnection();
    }

    /** Runs read-only or single-statement work. */
    public static <T> T query(SqlFunction<Connection, T> work) {
        try (Connection c = getConnection()) {
            return work.apply(c);
        } catch (SQLException e) {
            throw new DataAccessException(friendlyMessage(e), e);
        }
    }

    /** Runs several statements atomically: all succeed or none are saved. */
    public static <T> T inTransaction(SqlFunction<Connection, T> work) {
        try (Connection c = getConnection()) {
            c.setAutoCommit(false);
            try {
                T result = work.apply(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                safeRollback(c);
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException(friendlyMessage(e), e);
        }
    }

    /** Returns null when the database answers, otherwise a readable reason. */
    public static String checkConnection() {
        try (Connection c = getConnection()) {
            return c.isValid(3) ? null : "The database did not respond.";
        } catch (SQLException e) {
            return friendlyMessage(e);
        }
    }

    public static synchronized void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }

    private static void safeRollback(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ignored) {
            // connection already broken; nothing more to undo
        }
    }

    static String friendlyMessage(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        int code = e.getErrorCode();
        if (state.startsWith("08") || e instanceof java.sql.SQLTransientConnectionException) {
            return "Cannot reach the database. Start Docker Desktop and run scripts\\START-INTERNLINK.bat (or 2-start-database.bat), then try again.";
        }
        if (code == 1062 || state.equals("23505") || (state.startsWith("23") && msg(e).contains("duplicate"))) {
            return "A record with the same unique value (username, email or name) already exists.";
        }
        if (code == 1451 || code == 1452 || state.equals("23503")) {
            return "This record is linked to other data and cannot be changed that way.";
        }
        if (code == 1045) {
            return "The database rejected the username or password in the connection settings.";
        }
        return "Database error: " + e.getMessage();
    }

    private static String msg(SQLException e) {
        return e.getMessage() == null ? "" : e.getMessage().toLowerCase();
    }
}
