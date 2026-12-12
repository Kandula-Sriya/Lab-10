package com.internlink.service;

import com.internlink.config.Database;
import com.internlink.dao.ApplicationDao;
import com.internlink.dao.UserDao;
import com.internlink.dao.WorkRequestDao;
import com.internlink.model.Role;
import com.internlink.model.UserAccount;
import com.internlink.model.WorkRequestStatus;

import java.util.List;

/**
 * Admins manage the normal users of their own enterprise:
 * career office admins manage students, HR admins manage interviewers.
 */
public class UserService {

    private final UserDao userDao;
    private final ApplicationDao applicationDao;
    private final WorkRequestDao workRequestDao;

    public UserService(UserDao userDao, ApplicationDao applicationDao, WorkRequestDao workRequestDao) {
        this.userDao = userDao;
        this.applicationDao = applicationDao;
        this.workRequestDao = workRequestDao;
    }

    public List<UserAccount> listManagedUsers(UserAccount admin) {
        Validator.requireRole(admin, Role.UNIVERSITY_ADMIN, Role.COMPANY_ADMIN);
        return Database.query(c -> userDao.findByEnterpriseAndRole(c, admin.getEnterpriseId(), admin.getRole().managedRole()));
    }

    /** Active interviewers of the admin's company, for the scheduling drop-down. */
    public List<UserAccount> listActiveInterviewers(UserAccount admin) {
        Validator.requireRole(admin, Role.COMPANY_ADMIN);
        return listManagedUsers(admin).stream().filter(UserAccount::isActive).toList();
    }

    public UserAccount createManagedUser(UserAccount admin, UserAccount draft, String plainPassword) {
        Validator.requireRole(admin, Role.UNIVERSITY_ADMIN, Role.COMPANY_ADMIN);
        UserAccount u = clean(draft, admin.getRole().managedRole());
        u.setRole(admin.getRole().managedRole());
        u.setEnterpriseId(admin.getEnterpriseId());
        u.setEnterpriseName(admin.getEnterpriseName());
        u.setPasswordHash(PasswordHasher.hash(Validator.password(plainPassword)));
        return Database.query(c -> userDao.insert(c, u));
    }

    public void updateManagedUser(UserAccount admin, UserAccount edited, String newPasswordOrNull) {
        Validator.requireRole(admin, Role.UNIVERSITY_ADMIN, Role.COMPANY_ADMIN);
        UserAccount existing = ownedUser(admin, edited.getId());
        UserAccount u = clean(edited, existing.getRole());
        u.setId(existing.getId());
        String hash = (newPasswordOrNull == null || newPasswordOrNull.isEmpty())
                ? null : PasswordHasher.hash(Validator.password(newPasswordOrNull));
        Database.inTransaction(c -> {
            userDao.update(c, u);
            if (hash != null) {
                userDao.updatePassword(c, u.getId(), hash);
            }
            return null;
        });
    }

    public void deleteManagedUser(UserAccount admin, long userId) {
        Validator.requireRole(admin, Role.UNIVERSITY_ADMIN, Role.COMPANY_ADMIN);
        UserAccount target = ownedUser(admin, userId);
        Database.inTransaction(c -> {
            if (target.getRole() == Role.STUDENT && applicationDao.countActiveForStudent(c, userId) > 0) {
                throw new ValidationException(target.getFullName() + " has applications in progress. "
                        + "Deactivate the account instead, or delete it after those applications finish.");
            }
            if (target.getRole() == Role.INTERVIEWER && workRequestDao.countAssigned(c, userId, WorkRequestStatus.PENDING) > 0) {
                throw new ValidationException(target.getFullName() + " has interviews pending. "
                        + "Deactivate the account instead, or wait until the feedback is submitted.");
            }
            userDao.delete(c, userId);
            return null;
        });
    }

    /** A user editing their own contact details (any role). GPA is controlled by the career office. */
    public UserAccount updateOwnProfile(UserAccount actor, String fullName, String email, String program) {
        String name = Validator.required(fullName, "Full name", 120);
        String mail = Validator.email(email);
        String prog = actor.getRole() == Role.STUDENT ? Validator.optional(program, "Program", 120) : actor.getProgram();
        UserAccount copy = Database.query(c -> userDao.findById(c, actor.getId()))
                .orElseThrow(() -> new ValidationException("Your account no longer exists."));
        copy.setFullName(name);
        copy.setEmail(mail);
        copy.setProgram(prog);
        Database.query(c -> {
            userDao.update(c, copy);
            return null;
        });
        actor.setFullName(name);
        actor.setEmail(mail);
        actor.setProgram(prog);
        return actor;
    }

    private UserAccount ownedUser(UserAccount admin, long userId) {
        UserAccount target = Database.query(c -> userDao.findById(c, userId))
                .orElseThrow(() -> new ValidationException("That user no longer exists. Refresh the list."));
        if (target.getEnterpriseId() != admin.getEnterpriseId() || target.getRole() != admin.getRole().managedRole()) {
            throw new ValidationException("You can only manage " + admin.getRole().managedRole().label().toLowerCase()
                    + "s of " + admin.getEnterpriseName() + ".");
        }
        return target;
    }

    private UserAccount clean(UserAccount d, Role role) {
        UserAccount u = new UserAccount();
        u.setUsername(Validator.username(d.getUsername()));
        u.setFullName(Validator.required(d.getFullName(), "Full name", 120));
        u.setEmail(Validator.email(d.getEmail()));
        u.setActive(d.isActive());
        if (role == Role.STUDENT) {
            u.setProgram(Validator.required(d.getProgram(), "Program", 120));
            u.setGpa(Validator.gpa(d.getGpa()));
        } else {
            u.setJobTitle(Validator.required(d.getJobTitle(), "Job title", 120));
        }
        return u;
    }
}
