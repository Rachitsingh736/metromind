package com.metromind.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;

import com.metromind.dao.UserDAO;
import com.metromind.model.User;

class AuthServiceValidationTest {

    @Test
    void rejectsWeakPassengerRegistrationWithoutOpeningMysql() {
        AuthService auth = new AuthService(new UserDAO());
        assertThrows(IllegalArgumentException.class,
                () -> auth.registerPassenger("ab", "Campus12", "Ada Lovelace",
                        null, null, "REGULAR"));
        assertThrows(IllegalArgumentException.class,
                () -> auth.registerPassenger("ada_l", "short1", "Ada Lovelace",
                        null, null, "REGULAR"));
        assertThrows(IllegalArgumentException.class,
                () -> auth.registerPassenger("ada_l", "Campus12", "Ada Lovelace",
                        "not-an-email", null, "REGULAR"));
        assertThrows(IllegalArgumentException.class,
                () -> auth.registerPassenger("ada_l", "Campus12", "Ada Lovelace",
                        null, "12", "REGULAR"));
        assertThrows(IllegalArgumentException.class,
                () -> auth.registerPassenger("ada_l", "Campus12", "Ada Lovelace",
                        null, null, "VIP"));
    }

    @Test
    void loginFailsOnEmptyCredentials() {
        AuthService auth = new AuthService(new UserDAO());
        assertThrows(IllegalArgumentException.class, () -> auth.login(" ", "Campus12"));
        assertThrows(IllegalArgumentException.class, () -> auth.login("ada_l", ""));
    }

    @Test
    void unknownUserReturnsNullWithoutLeakingARole() throws Exception {
        UserDAO stub = new UserDAO() {
            @Override
            public User login(String username, String password) {
                return null;
            }
        };
        assertNull(new AuthService(stub).login("unknown_user", "Campus12"));
    }

    @Test
    void adminRoleAuthenticatesAndUnsupportedRolesAreRejected() throws Exception {
        UserDAO stub = new UserDAO() {
            @Override
            public User login(String username, String password) {
                if ("campus_admin".equals(username)) {
                    return new User(1, username, null, "ADMIN");
                }
                return new User(2, username, null, "STAFF");
            }
        };
        AuthService auth = new AuthService(stub);
        assertEquals("ADMIN", auth.login("campus_admin", "Campus12").getRole());
        assertThrows(IllegalArgumentException.class,
                () -> auth.login("other_user", "Campus12"));
    }
}
