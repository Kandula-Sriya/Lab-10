package com.internlink.dao;

import com.internlink.model.Application;
import com.internlink.model.ApplicationStatus;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ApplicationDao extends JdbcSupport implements CrudDao<Application> {

    private static final String SELECT =
            "SELECT a.id, a.student_id, a.posting_id, a.cover_note, a.status, a.created_at, a.updated_at, "
          + "s.full_name AS student_name, s.program AS student_program, s.gpa AS student_gpa, "
          + "uni.id AS university_id, uni.name AS university_name, p.title AS posting_title, "
          + "p.company_id AS company_id, co.name AS company_name "
          + "FROM applications a "
          + "JOIN users s ON s.id = a.student_id "
          + "JOIN enterprises uni ON uni.id = s.enterprise_id "
          + "JOIN postings p ON p.id = a.posting_id "
          + "JOIN enterprises co ON co.id = p.company_id";

    @Override
    public Application insert(Connection c, Application a) throws SQLException {
        LocalDateTime now = LocalDateTime.now();
        a.setCreatedAt(now);
        a.setUpdatedAt(now);
        a.setId(insertAndGetId(c,
                "INSERT INTO applications (student_id, posting_id, cover_note, status, created_at, updated_at) "
              + "VALUES (?, ?, ?, ?, ?, ?)",
                a.getStudentId(), a.getPostingId(), a.getCoverNote(), a.getStatus(), now, now));
        return a;
    }

    @Override
    public Optional<Application> findById(Connection c, long id) throws SQLException {
        return list(c, SELECT + " WHERE a.id = ?", this::map, id).stream().findFirst();
    }

    public List<Application> findByStudent(Connection c, long studentId) throws SQLException {
        return list(c, SELECT + " WHERE a.student_id = ? ORDER BY a.updated_at DESC, a.id DESC", this::map, studentId);
    }

    public boolean exists(Connection c, long studentId, long postingId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM applications WHERE student_id = ? AND posting_id = ?",
                studentId, postingId) > 0;
    }

    public long countActiveForStudent(Connection c, long studentId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM applications WHERE student_id = ? AND status IN "
                + "('SUBMITTED', 'REFERRED', 'INTERVIEW_SCHEDULED', 'INTERVIEWED', 'OFFERED')", studentId);
    }

    @Override
    public void update(Connection c, Application a) throws SQLException {
        a.setUpdatedAt(LocalDateTime.now());
        execute(c, "UPDATE applications SET cover_note = ?, status = ?, updated_at = ? WHERE id = ?",
                a.getCoverNote(), a.getStatus(), a.getUpdatedAt(), a.getId());
    }

    public void updateStatus(Connection c, long id, ApplicationStatus status) throws SQLException {
        execute(c, "UPDATE applications SET status = ?, updated_at = ? WHERE id = ?", status, LocalDateTime.now(), id);
    }

    @Override
    public boolean delete(Connection c, long id) throws SQLException {
        return execute(c, "DELETE FROM applications WHERE id = ?", id) > 0;
    }

    public Map<ApplicationStatus, Long> countByStatusForUniversity(Connection c, long universityId) throws SQLException {
        return grouped(c, "SELECT a.status, COUNT(*) FROM applications a JOIN users s ON s.id = a.student_id "
                + "WHERE s.enterprise_id = ? GROUP BY a.status", universityId);
    }

    public Map<ApplicationStatus, Long> countByStatusForCompany(Connection c, long companyId) throws SQLException {
        return grouped(c, "SELECT a.status, COUNT(*) FROM applications a JOIN postings p ON p.id = a.posting_id "
                + "WHERE p.company_id = ? GROUP BY a.status", companyId);
    }

    public Map<ApplicationStatus, Long> countByStatusForStudent(Connection c, long studentId) throws SQLException {
        return grouped(c, "SELECT status, COUNT(*) FROM applications WHERE student_id = ? GROUP BY status", studentId);
    }

    private Map<ApplicationStatus, Long> grouped(Connection c, String sql, Object... params) throws SQLException {
        Map<ApplicationStatus, Long> result = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            result.put(s, 0L);
        }
        list(c, sql, rs -> {
            result.put(enumValue(ApplicationStatus.class, rs.getString(1)), rs.getLong(2));
            return null;
        }, params);
        return result;
    }

    private Application map(ResultSet rs) throws SQLException {
        Application a = new Application();
        a.setId(rs.getLong("id"));
        a.setStudentId(rs.getLong("student_id"));
        a.setStudentName(rs.getString("student_name"));
        a.setStudentProgram(rs.getString("student_program"));
        a.setStudentGpa(rs.getBigDecimal("student_gpa"));
        a.setUniversityId(rs.getLong("university_id"));
        a.setUniversityName(rs.getString("university_name"));
        a.setPostingId(rs.getLong("posting_id"));
        a.setPostingTitle(rs.getString("posting_title"));
        a.setCompanyId(rs.getLong("company_id"));
        a.setCompanyName(rs.getString("company_name"));
        a.setCoverNote(rs.getString("cover_note"));
        a.setStatus(enumValue(ApplicationStatus.class, rs.getString("status")));
        a.setCreatedAt(dateTime(rs, "created_at"));
        a.setUpdatedAt(dateTime(rs, "updated_at"));
        return a;
    }
}
