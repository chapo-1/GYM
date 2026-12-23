package com.gym.crm.web.controller;

import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.facade.GymFacade;
import com.gym.crm.web.auth.AuthenticatedUser;
import com.gym.crm.web.docs.OpenApiDefinition;
import com.gym.crm.web.dto.request.ChangePasswordRequest;
import com.gym.crm.web.dto.request.LoginRequest;
import com.gym.crm.web.dto.request.UpdateUserStatusRequest;
import com.gym.crm.web.error.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Users", description = "Authentication, password management, and account activation for trainees and trainers")
public class UserController {

    private final GymFacade gymFacade;

    public UserController(GymFacade gymFacade) {
        this.gymFacade = Objects.requireNonNull(gymFacade, "gymFacade must not be null");
    }

    // Intentionally POST instead of the spec's GET: credentials must never travel in URLs/query params.
    @Operation(summary = "Authenticate user", description = "Verifies username and password credentials.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentication succeeded", content = @Content),
            @ApiResponse(responseCode = "400", description = "Validation error or malformed JSON",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid username or password",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> login(@Valid @RequestBody LoginRequest request) {
        boolean authenticated = gymFacade.authenticateUser(request.username(), request.password());
        if (!authenticated) {
            throw new AuthenticationException("Invalid username or password");
        }
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Change user password", description = "Updates the password for the authenticated user.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password updated", content = @Content),
            @ApiResponse(responseCode = "400", description = "Validation error or new password matches old password",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot change another user's password",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping(value = "/password", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, request.username());
        gymFacade.changeUserPassword(authenticatedUser.username(), request.oldPassword(), request.newPassword());
        return ResponseEntity.ok().build();
    }

    // Unified at the User level (1:1 with Trainee/Trainer) to avoid duplicating trainee/trainer endpoints; non-idempotent per spec.
    @Operation(
            summary = "Activate or deactivate user",
            description = "Non-idempotent status transition for a trainee or trainer account. Returns 409 if the user is already in the requested state."
    )
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User active status updated", content = @Content),
            @ApiResponse(responseCode = "400", description = "Validation error or malformed JSON",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot modify another user's status",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "User is already in the target active state",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PatchMapping(value = "/{username}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> updateActiveStatus(
            @Parameter(description = "Target user's username", required = true) @PathVariable String username,
            @Valid @RequestBody UpdateUserStatusRequest request,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        gymFacade.setUserActiveStatus(
                authenticatedUser.username(),
                authenticatedUser.password(),
                request.isActive()
        );
        return ResponseEntity.ok().build();
    }
}