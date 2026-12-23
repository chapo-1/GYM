package com.gym.crm.web.controller;

import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.facade.GymFacade;
import com.gym.crm.web.auth.AuthenticatedUser;
import com.gym.crm.web.dto.request.ChangePasswordRequest;
import com.gym.crm.web.dto.request.LoginRequest;
import com.gym.crm.web.dto.request.UpdateUserStatusRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final GymFacade gymFacade;

    public UserController(GymFacade gymFacade) {
        this.gymFacade = Objects.requireNonNull(gymFacade, "gymFacade must not be null");
    }

    // Intentionally POST instead of the spec's GET: credentials must never travel in URLs/query params.
    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> login(@Valid @RequestBody LoginRequest request) {
        boolean authenticated = gymFacade.authenticateUser(request.username(), request.password());
        if (!authenticated) {
            throw new AuthenticationException("Invalid username or password");
        }
        return ResponseEntity.ok().build();
    }

    @PutMapping(value = "/password", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, request.username());
        gymFacade.changeUserPassword(authenticatedUser.username(), request.oldPassword(), request.newPassword());
        return ResponseEntity.ok().build();
    }

    // Unified at the User level (1:1 with Trainee/Trainer) to avoid duplicating trainee/trainer endpoints; non-idempotent per spec.
    @PatchMapping(value = "/{username}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> updateActiveStatus(
            @PathVariable String username,
            @Valid @RequestBody UpdateUserStatusRequest request,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        gymFacade.setUserActiveStatus(
                authenticatedUser.username(),
                authenticatedUser.password(),
                request.isActive()
        );
        return ResponseEntity.ok().build();
    }
}