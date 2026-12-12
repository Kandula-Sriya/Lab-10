package com.internlink.service;

import com.internlink.config.Database;
import com.internlink.dao.UserDao;
import com.internlink.model.UserAccount;

/** Sign-in and password changes. */
public class AuthService {

    private final UserDao userDao;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    public UserAccount login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new ValidationException("Enter your username and password.");
        }
        UserAccount user = Database.query(c -> userDao.findByUsername(c, username.trim().toLowerCase()))
                .orElseThrow(() -> new ValidationException("Invalid username or password."));
        if (!PasswordHasher.verify(password, user.getPasswordHash())) {
            throw new ValidationException("Invalid username or password.");
        }
        if (!user.isActive()) {
            throw new ValidationException("This account is deactivated. Contact your administrator.");
        }
        return user;
    }

    public void changePassword(UserAccount actor, String currentPassword, String newPassword, String confirm) {
        UserAccount fresh = Database.query(c -> userDao.findById(c, actor.getId()))
                .orElseThrow(() -> new ValidationException("Your account no longer exists."));
        if (!PasswordHasher.verify(currentPassword, fresh.getPasswordHash())) {
            throw new ValidationException("Current password is incorrect.");
        }
        Validator.password(newPassword);
        if (!newPassword.equals(confirm)) {
            throw new ValidationException("New password and confirmation do not match.");
        }
        String hash = PasswordHasher.hash(newPassword);
        Database.query(c -> {
            userDao.updatePassword(c, actor.getId(), hash);
            return null;
        });
        actor.setPasswordHash(hash);
    }
}
