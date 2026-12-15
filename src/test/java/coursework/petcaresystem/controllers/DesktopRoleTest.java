package coursework.petcaresystem.controllers;

import coursework.petcaresystem.enums.UserRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DesktopRoleTest {
    @Test
    void onlyAdministratorsAndOwnersUseDesktop() {
        assertTrue(LoginController.desktopRoleAllowed(UserRole.ADMIN));
        assertTrue(LoginController.desktopRoleAllowed(UserRole.COMPANY_OWNER));
        assertFalse(LoginController.desktopRoleAllowed(UserRole.CLIENT));
        assertFalse(LoginController.desktopRoleAllowed(UserRole.EMPLOYEE));
    }
}
