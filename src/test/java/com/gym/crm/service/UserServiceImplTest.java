package com.gym.crm.service;

import com.gym.crm.dao.UserDao;
import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.model.User;
import com.gym.crm.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserDao userDao;

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl();
        userService.setUserDao(userDao);
    }

    @Test
    void authenticateReturnsTrueForMatchingCredentials() {
        User user = new User("John", "Smith", "John.Smith", "secret1234", true);
        when(userDao.findByUsername("John.Smith")).thenReturn(Optional.of(user));

        assertTrue(userService.authenticate(" John.Smith ", "secret1234"));
    }

    @Test
    void authenticateReturnsFalseForInvalidOrBlankCredentials() {
        User user = new User("John", "Smith", "John.Smith", "secret1234", true);
        when(userDao.findByUsername("John.Smith")).thenReturn(Optional.of(user));
        when(userDao.findByUsername("Unknown")).thenReturn(Optional.empty());

        assertFalse(userService.authenticate("John.Smith", "wrong"));
        assertFalse(userService.authenticate("Unknown", "secret1234"));
        assertFalse(userService.authenticate("   ", "secret1234"));
        assertFalse(userService.authenticate("John.Smith", ""));
        assertFalse(userService.authenticate(null, "secret1234"));
    }

    @Test
    void changePasswordUpdatesPasswordWhenValid() {
        User user = new User("John", "Smith", "John.Smith", "oldPass123", true);
        when(userDao.findByUsername("John.Smith")).thenReturn(Optional.of(user));

        userService.changePassword("John.Smith", "oldPass123", "newPass456");

        assertEquals("newPass456", user.getPassword());
    }

    @Test
    void changePasswordRejectsBlankSameOrInvalidOldPassword() {
        User user = new User("John", "Smith", "John.Smith", "oldPass123", true);
        when(userDao.findByUsername("John.Smith")).thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class,
                () -> userService.changePassword("John.Smith", "oldPass123", "   "));
        assertThrows(IllegalArgumentException.class,
                () -> userService.changePassword("John.Smith", "oldPass123", "oldPass123"));
        assertThrows(AuthenticationException.class,
                () -> userService.changePassword("John.Smith", "wrongOld", "newPass456"));
    }

    @Test
    void setActiveStatusChangesStateAndRejectsRedundantTransitions() {
        User user = new User("John", "Smith", "John.Smith", "pass123456", true);
        when(userDao.findByUsername("John.Smith")).thenReturn(Optional.of(user));

        assertThrows(IllegalStateException.class,
                () -> userService.setActiveStatus("John.Smith", "pass123456", true));

        User deactivated = userService.setActiveStatus("John.Smith", "pass123456", false);
        assertFalse(deactivated.getActive());

        assertThrows(IllegalStateException.class,
                () -> userService.setActiveStatus("John.Smith", "pass123456", false));

        User reactivated = userService.setActiveStatus("John.Smith", "pass123456", true);
        assertTrue(reactivated.getActive());
    }

    @Test
    void setActiveStatusRejectsInvalidCredentials() {
        when(userDao.findByUsername("Missing")).thenReturn(Optional.empty());

        assertThrows(AuthenticationException.class,
                () -> userService.setActiveStatus("Missing", "pass", false));
        assertThrows(AuthenticationException.class,
                () -> userService.setActiveStatus(null, "pass", false));
    }
}