package com.gym.crm.web.controller;

import com.gym.crm.facade.GymFacade;
import com.gym.crm.web.auth.AuthenticatedUser;
import com.gym.crm.web.docs.OpenApiDefinition;
import com.gym.crm.web.dto.request.AddTrainingRequest;
import com.gym.crm.web.dto.response.TrainingTypeResponse;
import com.gym.crm.web.error.ApiErrorResponse;
import com.gym.crm.web.mapper.GymDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping(value = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Trainings", description = "Training session creation and read-only training types lookup")
public class TrainingController {

    private final GymFacade gymFacade;
    private final GymDtoMapper mapper;

    public TrainingController(GymFacade gymFacade, GymDtoMapper mapper) {
        this.gymFacade = Objects.requireNonNull(gymFacade, "gymFacade must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    @Operation(
            summary = "Add a training session",
            description = "Creates a training between a trainee and a trainer using the trainer's specialization as the training type."
    )
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training created", content = @Content),
            @ApiResponse(responseCode = "400", description = "Validation error or malformed JSON",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Authenticated user must be either the trainee or trainer",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Trainee or trainer not found",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping(value = "/trainings", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> addTraining(
            @Valid @RequestBody AddTrainingRequest request,
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireParticipant(
                authenticatedUser, request.traineeUsername(), request.trainerUsername());
        gymFacade.addTraining(
                authenticatedUser.username(),
                authenticatedUser.password(),
                request.traineeUsername(),
                request.trainerUsername(),
                request.trainingName(),
                request.trainingDate(),
                request.trainingDuration()
        );
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get training types", description = "Returns the constant catalog of available training types.")
    @SecurityRequirement(name = OpenApiDefinition.BASIC_AUTH_SCHEME)
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training types retrieved",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = TrainingTypeResponse.class)))),
            @ApiResponse(responseCode = "401", description = "Invalid credentials",
                    content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
                            schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/training-types")
    public ResponseEntity<List<TrainingTypeResponse>> getTrainingTypes(
            @Parameter(hidden = true) @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        List<TrainingTypeResponse> types = gymFacade.getAllTrainingTypes(
                        authenticatedUser.username(),
                        authenticatedUser.password()
                )
                .stream()
                .map(mapper::toTrainingTypeResponse)
                .toList();
        return ResponseEntity.ok(types);
    }
}