package com.metromind.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;

import com.metromind.dao.UserDAO;

class AdminBootstrapServiceTest {

    static final class MemoryAdmins extends UserDAO {
        int admins;
        String createdUsername;

        @Override
        public int countAdmins() {
            return admins;
        }

        @Override
        public boolean createFirstAdmin(String username, String password) throws SQLException {
            if (admins > 0) {
                throw new SQLException("An ADMIN account already exists.");
            }
            createdUsername = username;
            admins = 1;
            return true;
        }
    }

    @Test
    void reportsWhenAnAdminAlreadyExists() throws Exception {
        MemoryAdmins store = new MemoryAdmins();
        store.admins = 1;
        AdminBootstrapService service = new AdminBootstrapService(store);
        assertTrue(service.adminExists());
    }

    @Test
    void refusesASecondBootstrap() {
        MemoryAdmins store = new MemoryAdmins();
        store.admins = 1;
        AdminBootstrapService service = new AdminBootstrapService(store);
        SQLException error = assertThrows(SQLException.class,
                () -> service.createFirstAdmin(
                        "campus_admin",
                        "Campus12".toCharArray(),
                        "Campus12".toCharArray()));
        assertTrue(error.getMessage().contains("already exists"));
    }

    @Test
    void createsTheFirstAdminWhenNoneExists() throws Exception {
        MemoryAdmins store = new MemoryAdmins();
        AdminBootstrapService service = new AdminBootstrapService(store);
        service.createFirstAdmin(
                "campus_admin",
                "Campus12".toCharArray(),
                "Campus12".toCharArray());
        assertEquals("campus_admin", store.createdUsername);
        assertEquals(1, store.admins);
    }

    @Test
    void rejectsMismatchedPasswords() {
        AdminBootstrapService service = new AdminBootstrapService(new MemoryAdmins());
        assertThrows(IllegalArgumentException.class,
                () -> service.createFirstAdmin(
                        "campus_admin",
                        "Campus12".toCharArray(),
                        "Campus99".toCharArray()));
    }
}
