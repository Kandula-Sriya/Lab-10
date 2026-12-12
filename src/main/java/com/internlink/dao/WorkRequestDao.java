package com.internlink.dao;

import com.internlink.model.ApplicationStatus;
import com.internlink.model.Role;
import com.internlink.model.WorkRequest;
import com.internlink.model.WorkRequestStatus;
import com.internlink.model.WorkRequestType;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class WorkRequestDao extends JdbcSupport implements CrudDao<WorkRequest> {

    private static final String SELECT =
            "SELECT w.id, w.type, w.status, w.application_id, w.sender_user_id, w.sender_enterprise_id, "
          + "w.receiver_enterprise_id, w.receiver_role, w.assigned_user_id, w.message, w.response, w.scheduled_at, "
          + "w.score, w.created_at, w.resolved_at, "
          + "su.full_name AS sender_name, se.name AS sender_enterprise_name, re.name AS receiver_enterprise_name, "
          + "au.full_name AS assigned_name, s.full_name AS student_name, s.program AS student_program, "
          + "s.gpa AS student_gpa, p.title AS posting_title, co.name AS company_name, "
          + "a.status AS application_status, a.cover_note AS cover_note "
          + "FROM work_requests w "
          + "LEFT JOIN users su ON su.id = w.sender_user_id "
          + "JOIN enterprises se ON se.id = w.sender_enterprise_id "
          + "JOIN enterprises re ON re.id = w.receiver_enterprise_id "
          + "LEFT JOIN users au ON au.id = w.assigned_user_id "
          + "JOIN applications a ON a.id = w.application_id "
          + "JOIN users s ON s.id = a.student_id "
          + "JOIN postings p ON p.id = a.posting_id "
          + "JOIN enterprises co ON co.id = p.company_id";

    private static final String ORDER = " ORDER BY w.created_at DESC, w.id DESC";

    @Override
    public WorkRequest insert(Connection c, WorkRequest w) throws SQLException {
        w.setCreatedAt(LocalDateTime.now());
        w.setId(insertAndGetId(c,
                "INSERT INTO work_requests (type, status, application_id, sender_user_id, sender_enterprise_id, "
              + "receiver_enterprise_id, receiver_role, assigned_user_id, message, response, scheduled_at, score, "
              + "created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                w.getType(), w.getStatus(), w.getApplicationId(), w.getSenderUserId(), w.getSenderEnterpriseId(),
                w.getReceiverEnterpriseId(), w.getReceiverRole(), w.getAssignedUserId(), w.getMessage(),
                w.getResponse(), w.getScheduledAt(), w.getScore(), w.getCreatedAt()));
        return w;
    }

    @Override
    public Optional<WorkRequest> findById(Connection c, long id) throws SQLException {
        return list(c, SELECT + " WHERE w.id = ?", this::map, id).stream().findFirst();
    }

    /** Requests addressed to a role inside an enterprise. A null status returns all statuses. */
    public List<WorkRequest> findInbox(Connection c, long enterpriseId, Role role, WorkRequestType type,
                                       WorkRequestStatus status) throws SQLException {
        if (status == null) {
            return list(c, SELECT + " WHERE w.receiver_enterprise_id = ? AND w.receiver_role = ? AND w.type = ?" + ORDER,
                    this::map, enterpriseId, role, type);
        }
        return list(c, SELECT + " WHERE w.receiver_enterprise_id = ? AND w.receiver_role = ? AND w.type = ? "
                + "AND w.status = ?" + ORDER, this::map, enterpriseId, role, type, status);
    }

    public List<WorkRequest> findAssignedTo(Connection c, long userId, WorkRequestStatus status) throws SQLException {
        if (status == null) {
            return list(c, SELECT + " WHERE w.assigned_user_id = ? AND w.type = 'INTERVIEW_ASSIGNMENT'"
                    + " ORDER BY w.scheduled_at, w.id", this::map, userId);
        }
        return list(c, SELECT + " WHERE w.assigned_user_id = ? AND w.type = 'INTERVIEW_ASSIGNMENT' AND w.status = ?"
                + " ORDER BY w.scheduled_at, w.id", this::map, userId, status);
    }

    /** Everything an enterprise sent or received, for the history / audit view. */
    public List<WorkRequest> findByEnterprise(Connection c, long enterpriseId) throws SQLException {
        return list(c, SELECT + " WHERE w.sender_enterprise_id = ? OR w.receiver_enterprise_id = ?" + ORDER,
                this::map, enterpriseId, enterpriseId);
    }

    public List<WorkRequest> findByApplication(Connection c, long applicationId) throws SQLException {
        return list(c, SELECT + " WHERE w.application_id = ? ORDER BY w.created_at, w.id", this::map, applicationId);
    }

    public long countPending(Connection c, long enterpriseId, Role role) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM work_requests WHERE receiver_enterprise_id = ? AND receiver_role = ? "
                + "AND status = 'PENDING'", enterpriseId, role);
    }

    public long countPending(Connection c, long enterpriseId, Role role, WorkRequestType type) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM work_requests WHERE receiver_enterprise_id = ? AND receiver_role = ? "
                + "AND type = ? AND status = 'PENDING'", enterpriseId, role, type);
    }

    public long countAssigned(Connection c, long userId, WorkRequestStatus status) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM work_requests WHERE assigned_user_id = ? "
                + "AND type = 'INTERVIEW_ASSIGNMENT' AND status = ?", userId, status);
    }

    /**
     * Closes a pending request. Only succeeds if it is still pending, so two admins cannot process the same
     * request twice.
     */
    public boolean resolve(Connection c, long id, WorkRequestStatus status, String response) throws SQLException {
        return execute(c, "UPDATE work_requests SET status = ?, response = ?, resolved_at = ? "
                + "WHERE id = ? AND status = 'PENDING'", status, response, LocalDateTime.now(), id) > 0;
    }

    public void setScore(Connection c, long id, int score) throws SQLException {
        execute(c, "UPDATE work_requests SET score = ? WHERE id = ?", score, id);
    }

    @Override
    public void update(Connection c, WorkRequest w) throws SQLException {
        execute(c, "UPDATE work_requests SET status = ?, message = ?, response = ?, scheduled_at = ?, score = ?, "
                 + "assigned_user_id = ? WHERE id = ?",
                w.getStatus(), w.getMessage(), w.getResponse(), w.getScheduledAt(), w.getScore(),
                w.getAssignedUserId(), w.getId());
    }

    @Override
    public boolean delete(Connection c, long id) throws SQLException {
        return execute(c, "DELETE FROM work_requests WHERE id = ?", id) > 0;
    }

    private WorkRequest map(ResultSet rs) throws SQLException {
        WorkRequest w = new WorkRequest();
        w.setId(rs.getLong("id"));
        w.setType(enumValue(WorkRequestType.class, rs.getString("type")));
        w.setStatus(enumValue(WorkRequestStatus.class, rs.getString("status")));
        w.setApplicationId(rs.getLong("application_id"));
        w.setSenderUserId(nullableLong(rs, "sender_user_id"));
        w.setSenderEnterpriseId(rs.getLong("sender_enterprise_id"));
        w.setReceiverEnterpriseId(rs.getLong("receiver_enterprise_id"));
        w.setReceiverRole(enumValue(Role.class, rs.getString("receiver_role")));
        w.setAssignedUserId(nullableLong(rs, "assigned_user_id"));
        w.setMessage(rs.getString("message"));
        w.setResponse(rs.getString("response"));
        w.setScheduledAt(dateTime(rs, "scheduled_at"));
        w.setScore(nullableInt(rs, "score"));
        w.setCreatedAt(dateTime(rs, "created_at"));
        w.setResolvedAt(dateTime(rs, "resolved_at"));
        w.setSenderName(rs.getString("sender_name"));
        w.setSenderEnterpriseName(rs.getString("sender_enterprise_name"));
        w.setReceiverEnterpriseName(rs.getString("receiver_enterprise_name"));
        w.setAssignedName(rs.getString("assigned_name"));
        w.setStudentName(rs.getString("student_name"));
        w.setStudentProgram(rs.getString("student_program"));
        w.setStudentGpa(rs.getBigDecimal("student_gpa"));
        w.setPostingTitle(rs.getString("posting_title"));
        w.setCompanyName(rs.getString("company_name"));
        w.setApplicationStatus(enumValue(ApplicationStatus.class, rs.getString("application_status")));
        w.setCoverNote(rs.getString("cover_note"));
        return w;
    }
}
