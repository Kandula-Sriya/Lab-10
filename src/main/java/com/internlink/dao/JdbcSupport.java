package com.internlink.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared JDBC helpers for the DAOs (null-safe parameter binding and column reading).
 *
 * <p>Date-times are stored in UTC. MySQL in Docker runs in UTC, so the demo rows that init.sql
 * creates with {@code DEFAULT CURRENT_TIMESTAMP} are UTC; the app converts its own local times to
 * UTC when writing and back to the computer's time zone when reading, so both agree on screen.
 */
public abstract class JdbcSupport {

    static final ZoneId DB_ZONE = ZoneOffset.UTC;

    /** Local wall-clock time of this computer to the UTC time stored in the database. */
    static LocalDateTime toDb(LocalDateTime local) {
        return local == null ? null
                : local.atZone(ZoneId.systemDefault()).withZoneSameInstant(DB_ZONE).toLocalDateTime();
    }

    /** UTC time stored in the database to the local wall-clock time of this computer. */
    static LocalDateTime fromDb(LocalDateTime utc) {
        return utc == null ? null
                : utc.atZone(DB_ZONE).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
    }

    @FunctionalInterface
    protected interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    protected <T> List<T> list(Connection c, String sql, RowMapper<T> mapper, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(mapper.map(rs));
                }
                return out;
            }
        }
    }

    protected int execute(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    protected long insertAndGetId(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("Insert did not return a generated id");
    }

    protected long count(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }

    protected void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            int idx = i + 1;
            if (p == null) {
                ps.setNull(idx, Types.NULL);
            } else if (p instanceof Enum<?> e) {
                ps.setString(idx, e.name());
            } else if (p instanceof LocalDateTime t) {
                ps.setObject(idx, toDb(t));
            } else if (p instanceof LocalDate d) {
                ps.setObject(idx, d);
            } else if (p instanceof BigDecimal b) {
                ps.setBigDecimal(idx, b);
            } else if (p instanceof Boolean b) {
                ps.setBoolean(idx, b);
            } else if (p instanceof Integer n) {
                ps.setInt(idx, n);
            } else if (p instanceof Long n) {
                ps.setLong(idx, n);
            } else {
                ps.setString(idx, p.toString());
            }
        }
    }

    protected static LocalDateTime dateTime(ResultSet rs, String col) throws SQLException {
        return fromDb(rs.getObject(col, LocalDateTime.class));
    }

    protected static LocalDate date(ResultSet rs, String col) throws SQLException {
        return rs.getObject(col, LocalDate.class);
    }

    protected static Long nullableLong(ResultSet rs, String col) throws SQLException {
        long v = rs.getLong(col);
        return rs.wasNull() ? null : v;
    }

    protected static Integer nullableInt(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }

    protected static <E extends Enum<E>> E enumValue(Class<E> type, String value) {
        return value == null ? null : Enum.valueOf(type, value);
    }
}
