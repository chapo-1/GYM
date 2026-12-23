package com.gym.crm.web.controller;

import com.gym.crm.facade.GymFacade;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.web.auth.AuthenticatedUser;
import com.gym.crm.web.docs.OpenApiDefinition;
import com.gym.crm.web.dto.request.TraineeRegistrationRequest;
import com.gym.crm.web.dto.request.UpdateTraineeProfileRequest;
import com.gym.crm.web.dto.request.UpdateTraineeTrainersRequest;
import com.gym.crm.web.dto.response.RegistrationResponse;
import com.gym.crm.web.dto.response.TraineeProfileResponse;
import com.gym.crm.web.dto.response.TraineeTrainingResponse;
import com.gym.crm.web.dto.response.TrainerSummaryDto;
import com.gym.crm.web.dto.response.UpdatedTraineeProfileResponse;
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
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping(value = "/api/v1/trainees", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Trainees", description = "Trainee registration, profile management, trainer assignments, and training history")
public class TraineeController {

    private final GymFacade gymFacade;
    private final GymDtoMapper mapper;

    public TraineeController(GymFacade gymFacade, GymDtoMapper mapper) {
        this.gymFacade = Objects.requireNonNull(gymFacade, "gymFacade must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    @Operation(summary = "Register a new trainee", description = "Creates a trainee account and returns generated credentials.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainee registered",
                    headers = @Header(name = "Location", description = "URI of the created trainee profile",
                            schema = @Schema(type = "string")),
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = RegistrationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error or malformed JSON",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RegistrationResponse> registerTrainee(
            @Valid @RequestBody TraineeRegistrationRequest request) {
        Trainee created = gymFacade.createTrainee(mapper.toTrainee(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{username}")
                .buildAndExpand(created.getUser().getUsername())
                .toUri();
        return ResponseEntity.created(location)
                .body(mapper.toRegistrationResponse(created.getUser()));
    }

    @Operation(summary = "Get trainee profile", description = "Returns profile details and assigned trainers for the authenticated trainee.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainee profile retrieved",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = TraineeProfileResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot access another trainee's profile",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{username}")
    public ResponseEntity<TraineeProfileResponse> getTraineeProfile(
            @Parameter(description = "Trainee username", required = true) @PathVariable String username,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        Trainee trainee = gymFacade.getTraineeByUsername(authenticatedUser.username(), authenticatedUser.password());
        return ResponseEntity.ok(mapper.toTraineeProfileResponse(trainee));
    }

    @Operation(summary = "Update trainee profile", description = "Replaces editable profile fields for the authenticated trainee.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainee profile updated",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = UpdatedTraineeProfileResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error or malformed JSON",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot modify another trainee's profile",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping(value = "/{username}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UpdatedTraineeProfileResponse> updateTraineeProfile(
            @Parameter(description = "Trainee username", required = true) @PathVariable String username,
            @Valid @RequestBody UpdateTraineeProfileRequest request,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        Trainee updated = gymFacade.updateTrainee(
                authenticatedUser.username(),
                authenticatedUser.password(),
                mapper.toTrainee(request)
        );
        return ResponseEntity.ok(mapper.toUpdatedTraineeProfileResponse(updated));
    }

    @Operation(summary = "Delete trainee profile", description = "Hard-deletes the trainee profile and cascade-deletes associated trainings.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainee profile deleted", content = @Content),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot delete another trainee's profile",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @DeleteMapping("/{username}")
    public ResponseEntity<Void> deleteTraineeProfile(
            @Parameter(description = "Trainee username", required = true) @PathVariable String username,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        gymFacade.deleteTraineeByUsername(authenticatedUser.username(), authenticatedUser.password());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get unassigned active trainers", description = "Lists active trainers who are not currently assigned to this trainee.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Unassigned active trainers retrieved",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = TrainerSummaryDto.class)))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot view another trainee's unassigned trainers",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{username}/unassigned-trainers")
    public ResponseEntity<List<TrainerSummaryDto>> getUnassignedActiveTrainers(
            @Parameter(description = "Trainee username", required = true) @PathVariable String username,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        List<Trainer> trainers = gymFacade.getUnassignedActiveTrainers(
                authenticatedUser.username(),
                authenticatedUser.password()
        );
        return ResponseEntity.ok(mapper.toTrainerSummaries(trainers));
    }

    @Operation(summary = "Replace trainee's assigned trainers", description = "Idempotently replaces the trainee's full list of assigned active trainers.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainers list updated",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = TrainerSummaryDto.class)))),
            @ApiResponse(responseCode = "400", description = "Validation error or inactive trainer supplied",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot modify another trainee's trainers",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "One or more requested trainers not found",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping(value = "/{username}/trainers", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<TrainerSummaryDto>> updateTraineeTrainers(
            @Parameter(description = "Trainee username", required = true) @PathVariable String username,
            @Valid @RequestBody UpdateTraineeTrainersRequest request,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        Trainee updated = gymFacade.updateTraineeTrainersList(
                authenticatedUser.username(),
                authenticatedUser.password(),
                request.trainerUsernames()
        );
        return ResponseEntity.ok(mapper.toTrainerSummaries(updated.getTrainers()));
    }

    @Operation(summary = "Get trainee trainings", description = "Returns the trainee's trainings filtered by optional date range, trainer name, and training type.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainings retrieved",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = TraineeTrainingResponse.class)))),
            @ApiResponse(responseCode = "400", description = "Invalid date format or periodFrom is after periodTo",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Cannot view another trainee's trainings",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{username}/trainings")
    public ResponseEntity<List<TraineeTrainingResponse>> getTraineeTrainings(
            @Parameter(description = "Trainee username", required = true) @PathVariable String username,
            @Parameter(description = "Inclusive start date (ISO-8601, e.g. 2026-01-01)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @Parameter(description = "Inclusive end date (ISO-8601, e.g. 2026-12-31)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @Parameter(description = "Partial case-insensitive trainer name filter")
            @RequestParam(required = false) String trainerName,
            @Parameter(description = "Case-insensitive training type name filter")
            @RequestParam(required = false) String trainingType,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        List<Training> trainings = gymFacade.getTraineeTrainings(
                authenticatedUser.username(),
                authenticatedUser.password(),
                periodFrom,
                periodTo,
                trainerName,
                trainingType
        );
        List<TraineeTrainingResponse> response = trainings.stream()
                .map(mapper::toTraineeTrainingResponse)
                .toList();
        return ResponseEntity.ok(response);
    }
}