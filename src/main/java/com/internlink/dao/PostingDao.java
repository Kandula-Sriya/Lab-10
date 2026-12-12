package com.internlink.dao;

import com.internlink.model.Posting;
import com.internlink.model.PostingStatus;
import com.internlink.model.WorkMode;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class PostingDao extends JdbcSupport implements CrudDao<Posting> {

    private static final String SELECT =
            "SELECT p.id, p.company_id, p.title, p.description, p.location, p.work_mode, p.stipend, p.openings, "
          + "p.deadline, p.status, p.created_at, e.name AS company_name, "
          + "(SELECT COUNT(*) FROM applications a WHERE a.posting_id = p.id) AS applicant_count "
          + "FROM postings p JOIN enterprises e ON e.id = p.company_id";

    @Override
    public Posting insert(Connection c, Posting p) throws SQLException {
        p.setCreatedAt(LocalDateTime.now());
        p.setId(insertAndGetId(c,
                "INSERT INTO postings (company_id, title, description, location, work_mode, stipend, openings, "
              + "deadline, status, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                p.getCompanyId(), p.getTitle(), p.getDescription(), p.getLocation(), p.getWorkMode(),
                p.getStipend(), p.getOpenings(), p.getDeadline(), p.getStatus(), p.getCreatedAt()));
        return p;
    }

    @Override
    public Optional<Posting> findById(Connection c, long id) throws SQLException {
        return list(c, SELECT + " WHERE p.id = ?", this::map, id).stream().findFirst();
    }

    /** Open postings from every company that are still before their deadline, optionally filtered by keyword. */
    public List<Posting> findOpen(Connection c, String keyword) throws SQLException {
        String like = "%" + (keyword == null ? "" : keyword.trim().toLowerCase()) + "%";
        return list(c, SELECT + " WHERE p.status = 'OPEN' AND p.openings > 0 AND (p.deadline IS NULL OR p.deadline >= ?) "
                + "AND (LOWER(p.title) LIKE ? OR LOWER(p.description) LIKE ? OR LOWER(p.location) LIKE ? "
                + "OR LOWER(e.name) LIKE ?) ORDER BY p.created_at DESC, p.id DESC",
                this::map, LocalDate.now(), like, like, like, like);
    }

    public List<Posting> findByCompany(Connection c, long companyId) throws SQLException {
        return list(c, SELECT + " WHERE p.company_id = ? ORDER BY p.status DESC, p.created_at DESC, p.id DESC",
                this::map, companyId);
    }

    @Override
    public void update(Connection c, Posting p) throws SQLException {
        execute(c, "UPDATE postings SET title = ?, description = ?, location = ?, work_mode = ?, stipend = ?, "
                 + "openings = ?, deadline = ?, status = ? WHERE id = ?",
                p.getTitle(), p.getDescription(), p.getLocation(), p.getWorkMode(), p.getStipend(),
                p.getOpenings(), p.getDeadline(), p.getStatus(), p.getId());
    }

    /** Takes one opening when an offer is accepted; closes the posting when none are left. */
    public boolean fillOneOpening(Connection c, long postingId) throws SQLException {
        int rows = execute(c, "UPDATE postings SET openings = openings - 1 WHERE id = ? AND openings > 0", postingId);
        execute(c, "UPDATE postings SET status = 'CLOSED' WHERE id = ? AND openings = 0", postingId);
        return rows > 0;
    }

    @Override
    public boolean delete(Connection c, long id) throws SQLException {
        return execute(c, "DELETE FROM postings WHERE id = ?", id) > 0;
    }

    public long countOpenByCompany(Connection c, long companyId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM postings WHERE company_id = ? AND status = 'OPEN'", companyId);
    }

    public long countOpen(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM postings WHERE status = 'OPEN' AND openings > 0 "
                + "AND (deadline IS NULL OR deadline >= ?)", LocalDate.now());
    }

    private Posting map(ResultSet rs) throws SQLException {
        Posting p = new Posting();
        p.setId(rs.getLong("id"));
        p.setCompanyId(rs.getLong("company_id"));
        p.setCompanyName(rs.getString("company_name"));
        p.setTitle(rs.getString("title"));
        p.setDescription(rs.getString("description"));
        p.setLocation(rs.getString("location"));
        p.setWorkMode(enumValue(WorkMode.class, rs.getString("work_mode")));
        p.setStipend(rs.getString("stipend"));
        p.setOpenings(rs.getInt("openings"));
        p.setDeadline(date(rs, "deadline"));
        p.setStatus(enumValue(PostingStatus.class, rs.getString("status")));
        p.setCreatedAt(dateTime(rs, "created_at"));
        p.setApplicantCount(rs.getInt("applicant_count"));
        return p;
    }
}
