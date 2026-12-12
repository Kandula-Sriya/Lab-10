package com.internlink.dao;

import com.internlink.model.Role;
import com.internlink.model.UserAccount;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class UserDao extends JdbcSupport implements CrudDao<UserAccount> {

    private static final String SELECT =
            "SELECT u.id, u.username, u.password_hash, u.full_name, u.email, u.role, u.enterprise_id, u.program, "
          + "u.gpa, u.job_title, u.active, u.created_at, e.name AS enterprise_name "
          + "FROM users u JOIN enterprises e ON e.id = u.enterprise_id";

    @Override
    public UserAccount insert(Connection c, UserAccount u) throws SQLException {
        u.setCreatedAt(LocalDateTime.now());
        u.setId(insertAndGetId(c,
                "INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, program, gpa, "
              + "job_title, active, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                u.getUsername(), u.getPasswordHash(), u.getFullName(), u.getEmail(), u.getRole(),
                u.getEnterpriseId(), u.getProgram(), u.getGpa(), u.getJobTitle(), u.isActive(), u.getCreatedAt()));
        return u;
    }

    @Override
    public Optional<UserAccount> findById(Connection c, long id) throws SQLException {
        return list(c, SELECT + " WHERE u.id = ?", this::map, id).stream().findFirst();
    }

    public Optional<UserAccount> findByUsername(Connection c, String username) throws SQLException {
        return list(c, SELECT + " WHERE u.username = ?", this::map, username).stream().findFirst();
    }

    public List<UserAccount> findByEnterpriseAndRole(Connection c, long enterpriseId, Role role) throws SQLException {
        return list(c, SELECT + " WHERE u.enterprise_id = ? AND u.role = ? ORDER BY u.full_name",
                this::map, enterpriseId, role);
    }

    public long countByEnterpriseAndRole(Connection c, long enterpriseId, Role role) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM users WHERE enterprise_id = ? AND role = ?", enterpriseId, role);
    }

    @Override
    public void update(Connection c, UserAccount u) throws SQLException {
        execute(c, "UPDATE users SET username = ?, full_name = ?, email = ?, program = ?, gpa = ?, job_title = ?, "
                 + "active = ? WHERE id = ?",
                u.getUsername(), u.getFullName(), u.getEmail(), u.getProgram(), u.getGpa(), u.getJobTitle(),
                u.isActive(), u.getId());
    }

    public void updatePassword(Connection c, long userId, String passwordHash) throws SQLException {
        execute(c, "UPDATE users SET password_hash = ? WHERE id = ?", passwordHash, userId);
    }

    @Override
    public boolean delete(Connection c, long id) throws SQLException {
        return execute(c, "DELETE FROM users WHERE id = ?", id) > 0;
    }

    private UserAccount map(ResultSet rs) throws SQLException {
        UserAccount u = new UserAccount();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setRole(enumValue(Role.class, rs.getString("role")));
        u.setEnterpriseId(rs.getLong("enterprise_id"));
        u.setEnterpriseName(rs.getString("enterprise_name"));
        u.setProgram(rs.getString("program"));
        u.setGpa(rs.getBigDecimal("gpa"));
        u.setJobTitle(rs.getString("job_title"));
        u.setActive(rs.getBoolean("active"));
        u.setCreatedAt(dateTime(rs, "created_at"));
        return u;
    }
}
