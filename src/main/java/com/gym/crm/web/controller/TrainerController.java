package com.gym.crm.web.controller;

import com.gym.crm.facade.GymFacade;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.web.auth.AuthenticatedUser;
import com.gym.crm.web.docs.OpenApiDefinition;
import com.gym.crm.web.dto.request.TrainerRegistrationRequest;
import com.gym.crm.web.dto.request.UpdateTrainerProfileRequest;
import com.gym.crm.web.dto.response.RegistrationResponse;
import com.gym.crm.web.dto.response.TrainerProfileResponse;
import com.gym.crm.web.dto.response.TrainerTrainingResponse;
import com.gym.crm.web.dto.response.UpdatedTrainerProfileResponse;
import com.gym.crm.web.error.ApiErrorResponse;
import com.gym.crm.web.mapper.GymDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping(value = "/api/v1/trainers", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Trainers", description = "Trainer registration, profile management, and training history")
public class TrainerController {

    private final GymFacade gymFacade;
    private final GymDtoMapper mapper;

    public TrainerController(GymFacade gymFacade, GymDtoMapper mapper) {
        this.gymFacade = Objects.requireNonNull(gymFacade, "gymFacade must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    @Operation(summary = "Register a new trainer", description = "Creates a trainer account with an existing specialization and returns generated credentials.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainer registered",
                    headers = @Header(name = "Location", description = "URI of the created trainer profile",
                            schema = @Schema(type = "string")),
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = RegistrationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error or malformed JSON",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Requested specialization training type does not exist",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RegistrationResponse> registerTrainer(
            @Valid @RequestBody TrainerRegistrationRequest request) {
        Trainer created = gymFacade.createTrainer(mapper.toTrainer(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{username}")
                .buildAndExpand(created.getUser().getUsername())
                .toUri();
        return ResponseEntity.created(location)
                .body(mapper.toRegistrationResponse(created.getUser()));
    }

    @Operation(summary = "Get trainer profile", description = "Returns profile details and assigned trainees for the authenticated trainer.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainer profile retrieved",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TrainerProfileResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot access another trainer's profile",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{username}")
    public ResponseEntity<TrainerProfileResponse> getTrainerProfile(
            @Parameter(description = "Trainer username", required = true) @PathVariable String username,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        Trainer trainer = gymFacade.getTrainerByUsername(authenticatedUser.username(), authenticatedUser.password());
        return ResponseEntity.ok(mapper.toTrainerProfileResponse(trainer));
    }

    @Operation(summary = "Update trainer profile", description = "Replaces editable profile fields for the authenticated trainer; specialization is read-only.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainer profile updated",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdatedTrainerProfileResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error or malformed JSON",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot modify another trainer's profile",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping(value = "/{username}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UpdatedTrainerProfileResponse> updateTrainerProfile(
            @Parameter(description = "Trainer username", required = true) @PathVariable String username,
            @Valid @RequestBody UpdateTrainerProfileRequest request,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        Trainer updated = gymFacade.updateTrainer(
                authenticatedUser.username(),
                authenticatedUser.password(),
                mapper.toTrainer(request)
        );
        return ResponseEntity.ok(mapper.toUpdatedTrainerProfileResponse(updated));
    }

    @Operation(summary = "Get trainer trainings", description = "Returns the trainer's trainings filtered by optional date range and trainee name.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainings retrieved",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = TrainerTrainingResponse.class)))),
            @ApiResponse(responseCode = "400", description = "Invalid date format or periodFrom is after periodTo",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot view another trainer's trainings",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{username}/trainings")
    public ResponseEntity<List<TrainerTrainingResponse>> getTrainerTrainings(
            @Parameter(description = "Trainer username", required = true) @PathVariable String username,
            @Parameter(description = "Inclusive start date (ISO-8601, e.g. 2026-01-01)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @Parameter(description = "Inclusive end date (ISO-8601, e.g. 2026-12-31)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @Parameter(description = "Partial case-insensitive trainee name filter")
            @RequestParam(required = false) String traineeName,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        List<Training> trainings = gymFacade.getTrainerTrainings(
                authenticatedUser.username(),
                authenticatedUser.password(),
                periodFrom,
                periodTo,
                traineeName
        );
        List<TrainerTrainingResponse> response = trainings.stream()
                .map(mapper::toTrainerTrainingResponse)
                .toList();
        return ResponseEntity.ok(response);
    }
}