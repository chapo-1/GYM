package com.gym.crm.web.auth;

public record AuthenticatedUser(
        String username,
        String password
) {
    public static final String REQUEST_ATTRIBUTE = AuthenticatedUser.class.getName();

    @Override
    public String toString() {
        return "AuthenticatedUser[username=" + username + ", password=[PROTECTED]]";
    }
}