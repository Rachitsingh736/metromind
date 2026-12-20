package com.metromind;

import java.io.Console;
import java.sql.SQLException;
import java.util.Arrays;

import com.metromind.service.AdminBootstrapService;
import com.metromind.util.DatabaseProbe;

/**
 * One-time local first-admin setup. Not part of passenger registration.
 */
public final class AdminBootstrap {

    public static void main(String[] args) {
        System.out.println("MetroMind admin bootstrap");
        System.out.println("This creates the first ADMIN account only.");

        DatabaseProbe.Result probe = DatabaseProbe.probe();
        if (!probe.ok()) {
            System.err.println(probe.message());
            System.exit(1);
        }
        System.out.println(probe.message());

        AdminBootstrapService service = new AdminBootstrapService();
        try {
            if (service.adminExists()) {
                System.err.println(
                        "An ADMIN account already exists. Bootstrap refused.");
                System.exit(2);
            }
        } catch (SQLException error) {
            System.err.println("Could not check existing admin accounts.");
            System.exit(1);
        }

        Console console = System.console();
        if (console == null) {
            System.err.println(
                    "No interactive console. Run this from an interactive terminal instead of a");
            System.err.println("background Maven job. See README.md.");
            System.exit(3);
        }

        String username = console.readLine("Admin username: ");
        char[] password = console.readPassword("Admin password: ");
        char[] confirm = console.readPassword("Confirm password: ");
        try {
            service.createFirstAdmin(username, password, confirm);
            System.out.println("First admin account created. You can log in to MetroMind.");
        } catch (IllegalArgumentException error) {
            System.err.println(error.getMessage());
            System.exit(4);
        } catch (SQLException error) {
            System.err.println("Admin account was not created.");
            System.exit(1);
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
            if (confirm != null) {
                Arrays.fill(confirm, '\0');
            }
        }
    }
}
