package com.gym.crm.service.impl;

import com.gym.crm.dao.UserDao;
import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.model.User;
import com.gym.crm.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Slf4j
@Service
public class UserServiceImpl implements UserService {

    private UserDao userDao;

    @Autowired
    public void setUserDao(UserDao userDao) {
        this.userDao = Objects.requireNonNull(userDao, "userDao must not be null");
    }

    @Override
    @Transactional(readOnly = true)
    public boolean authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            return false;
        }
        String normalizedUsername = username.trim();
        return userDao.findByUsername(normalizedUsername)
                .map(user -> Objects.equals(user.getPassword(), password))
                .orElse(false);
    }

    @Override
    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("New password must not be blank");
        }
        User user = authenticateAndGet(username, oldPassword);
        if (Objects.equals(oldPassword, newPassword)) {
            throw new IllegalArgumentException("New password must be different from old password");
        }
        user.setPassword(newPassword);
        log.info("Changed password for username='{}'", user.getUsername());
    }

    @Override
    @Transactional
    public User setActiveStatus(String username, String password, boolean targetActive) {
        User user = authenticateAndGet(username, password);
        boolean currentActive = Boolean.TRUE.equals(user.getActive());
        if (currentActive == targetActive) {
            String state = targetActive ? "active" : "inactive";
            log.warn("Cannot change status for username='{}': user is already {}", user.getUsername(), state);
            throw new IllegalStateException("User is already " + state + ": " + user.getUsername());
        }
        user.setActive(targetActive);
        log.info("Updated active status for username='{}' to {}", user.getUsername(), targetActive);
        return user;
    }

    private User authenticateAndGet(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            log.warn("User authentication failed: missing credentials");
            throw new AuthenticationException("Invalid user credentials");
        }
        String normalizedUsername = username.trim();
        User user = userDao.findByUsername(normalizedUsername)
                .orElseThrow(() -> {
                    log.warn("User authentication failed for username='{}'", normalizedUsername);
                    return new AuthenticationException("Invalid user credentials");
                });
        if (!Objects.equals(user.getPassword(), password)) {
            log.warn("User authentication failed for username='{}'", normalizedUsername);
            throw new AuthenticationException("Invalid user credentials");
        }
        return user;
    }
}