package com.gym.crm.service;

import com.gym.crm.model.User;

public interface UserService {

    boolean authenticate(String username, String password);

    void changePassword(String username, String oldPassword, String newPassword);

    User setActiveStatus(String username, String password, boolean targetActive);
}