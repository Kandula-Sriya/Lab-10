package com.internlink.dao;

import com.internlink.model.Enterprise;
import com.internlink.model.EnterpriseType;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class EnterpriseDao extends JdbcSupport implements CrudDao<Enterprise> {

    private static final String SELECT = "SELECT id, name, type, city, created_at FROM enterprises";

    @Override
    public Enterprise insert(Connection c, Enterprise e) throws SQLException {
        e.setCreatedAt(LocalDateTime.now());
        e.setId(insertAndGetId(c, "INSERT INTO enterprises (name, type, city, created_at) VALUES (?, ?, ?, ?)",
                e.getName(), e.getType(), e.getCity(), e.getCreatedAt()));
        return e;
    }

    @Override
    public Optional<Enterprise> findById(Connection c, long id) throws SQLException {
        return list(c, SELECT + " WHERE id = ?", this::map, id).stream().findFirst();
    }

    public List<Enterprise> findAll(Connection c) throws SQLException {
        return list(c, SELECT + " ORDER BY type, name", this::map);
    }

    public List<Enterprise> findByType(Connection c, EnterpriseType type) throws SQLException {
        return list(c, SELECT + " WHERE type = ? ORDER BY name", this::map, type);
    }

    @Override
    public void update(Connection c, Enterprise e) throws SQLException {
        execute(c, "UPDATE enterprises SET name = ?, type = ?, city = ? WHERE id = ?",
                e.getName(), e.getType(), e.getCity(), e.getId());
    }

    @Override
    public boolean delete(Connection c, long id) throws SQLException {
        return execute(c, "DELETE FROM enterprises WHERE id = ?", id) > 0;
    }

    private Enterprise map(ResultSet rs) throws SQLException {
        Enterprise e = new Enterprise(rs.getLong("id"), rs.getString("name"),
                enumValue(EnterpriseType.class, rs.getString("type")), rs.getString("city"));
        e.setCreatedAt(dateTime(rs, "created_at"));
        return e;
    }
}
