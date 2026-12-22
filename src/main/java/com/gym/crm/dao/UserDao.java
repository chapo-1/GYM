package com.gym.crm.dao;

import com.gym.crm.model.User;

import java.util.Optional;

public interface UserDao {
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);
}