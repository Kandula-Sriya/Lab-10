package com.internlink.service;

import com.internlink.config.Database;
import com.internlink.dao.PostingDao;
import com.internlink.model.Posting;
import com.internlink.model.PostingStatus;
import com.internlink.model.Role;
import com.internlink.model.UserAccount;

import java.time.LocalDate;
import java.util.List;

/** Companies publish and maintain internship postings; everyone signed in can browse open ones. */
public class PostingService {

    private final PostingDao postingDao;

    public PostingService(PostingDao postingDao) {
        this.postingDao = postingDao;
    }

    public List<Posting> browseOpen(String keyword) {
        return Database.query(c -> postingDao.findOpen(c, keyword));
    }

    public List<Posting> listForCompany(UserAccount hr) {
        Validator.requireRole(hr, Role.COMPANY_ADMIN);
        return Database.query(c -> postingDao.findByCompany(c, hr.getEnterpriseId()));
    }

    public Posting save(UserAccount hr, Posting draft) {
        Validator.requireRole(hr, Role.COMPANY_ADMIN);
        Posting p = new Posting();
        p.setId(draft.getId());
        p.setCompanyId(hr.getEnterpriseId());
        p.setCompanyName(hr.getEnterpriseName());
        p.setTitle(Validator.required(draft.getTitle(), "Title", 150));
        p.setDescription(Validator.minLength(draft.getDescription(), "Description", 20, 4000));
        p.setLocation(Validator.required(draft.getLocation(), "Location", 120));
        p.setStipend(Validator.optional(draft.getStipend(), "Stipend", 60));
        if (draft.getWorkMode() == null) {
            throw new ValidationException("Choose a work mode.");
        }
        p.setWorkMode(draft.getWorkMode());
        if (draft.getOpenings() < 0 || draft.getOpenings() > 500) {
            throw new ValidationException("Openings must be between 0 and 500.");
        }
        p.setOpenings(draft.getOpenings());
        p.setStatus(draft.getStatus() == null ? PostingStatus.OPEN : draft.getStatus());
        if (p.getStatus() == PostingStatus.OPEN) {
            if (p.getOpenings() == 0) {
                throw new ValidationException("An open posting needs at least one opening.");
            }
            if (draft.getDeadline() != null && draft.getDeadline().isBefore(LocalDate.now())) {
                throw new ValidationException("The deadline of an open posting cannot be in the past.");
            }
        }
        p.setDeadline(draft.getDeadline());

        return Database.query(c -> {
            if (p.isNew()) {
                return postingDao.insert(c, p);
            }
            Posting existing = postingDao.findById(c, p.getId())
                    .orElseThrow(() -> new ValidationException("That posting no longer exists. Refresh the list."));
            if (existing.getCompanyId() != hr.getEnterpriseId()) {
                throw new ValidationException("You can only edit your own company's postings.");
            }
            postingDao.update(c, p);
            return p;
        });
    }

    public void delete(UserAccount hr, long postingId) {
        Validator.requireRole(hr, Role.COMPANY_ADMIN);
        Database.inTransaction(c -> {
            Posting existing = postingDao.findById(c, postingId)
                    .orElseThrow(() -> new ValidationException("That posting no longer exists. Refresh the list."));
            if (existing.getCompanyId() != hr.getEnterpriseId()) {
                throw new ValidationException("You can only delete your own company's postings.");
            }
            if (existing.getApplicantCount() > 0) {
                throw new ValidationException("This posting has " + existing.getApplicantCount()
                        + " application(s). Set its status to Closed instead of deleting it.");
            }
            postingDao.delete(c, postingId);
            return null;
        });
    }
}
