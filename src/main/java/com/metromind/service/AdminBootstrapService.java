package com.metromind.service;

import java.sql.SQLException;
import java.util.Arrays;

import com.metromind.dao.UserDAO;
import com.metromind.util.PasswordRules;

public class AdminBootstrapService {

    private final UserDAO userDAO;

    public AdminBootstrapService() {
        this(new UserDAO());
    }

    public AdminBootstrapService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public boolean adminExists() throws SQLException {
        return userDAO.countAdmins() > 0;
    }

    public void createFirstAdmin(String username, char[] password, char[] confirm)
            throws SQLException {

        if (username == null || !username.trim().matches("[a-zA-Z0-9_]{3,50}")) {
            throw new IllegalArgumentException(
                    "Username must be 3-50 characters and use only letters, numbers, and underscores.");
        }
        PasswordRules.validate(password);
        if (!PasswordRules.same(password, confirm)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        String secret = new String(password);
        try {
            boolean created = userDAO.createFirstAdmin(username.trim(), secret);
            if (!created) {
                throw new SQLException("Admin account could not be created.");
            }
        } finally {
            Arrays.fill(password, '\0');
            if (confirm != null) {
                Arrays.fill(confirm, '\0');
            }
        }
    }
}
