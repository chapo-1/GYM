package com.gym.crm.web.controller;

import com.gym.crm.facade.GymFacade;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.web.auth.AuthenticatedUser;
import com.gym.crm.web.dto.request.TraineeRegistrationRequest;
import com.gym.crm.web.dto.request.UpdateTraineeProfileRequest;
import com.gym.crm.web.dto.request.UpdateTraineeTrainersRequest;
import com.gym.crm.web.dto.response.RegistrationResponse;
import com.gym.crm.web.dto.response.TraineeProfileResponse;
import com.gym.crm.web.dto.response.TraineeTrainingResponse;
import com.gym.crm.web.dto.response.TrainerSummaryDto;
import com.gym.crm.web.dto.response.UpdatedTraineeProfileResponse;
import com.gym.crm.web.mapper.GymDtoMapper;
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
public class TraineeController {

    private final GymFacade gymFacade;
    private final GymDtoMapper mapper;

    public TraineeController(GymFacade gymFacade, GymDtoMapper mapper) {
        this.gymFacade = Objects.requireNonNull(gymFacade, "gymFacade must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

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

    @GetMapping("/{username}")
    public ResponseEntity<TraineeProfileResponse> getTraineeProfile(
            @PathVariable String username,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        Trainee trainee = gymFacade.getTraineeByUsername(authenticatedUser.username(), authenticatedUser.password());
        return ResponseEntity.ok(mapper.toTraineeProfileResponse(trainee));
    }

    @PutMapping(value = "/{username}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UpdatedTraineeProfileResponse> updateTraineeProfile(
            @PathVariable String username,
            @Valid @RequestBody UpdateTraineeProfileRequest request,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        Trainee updated = gymFacade.updateTrainee(
                authenticatedUser.username(),
                authenticatedUser.password(),
                mapper.toTrainee(request)
        );
        return ResponseEntity.ok(mapper.toUpdatedTraineeProfileResponse(updated));
    }

    @DeleteMapping("/{username}")
    public ResponseEntity<Void> deleteTraineeProfile(
            @PathVariable String username,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        gymFacade.deleteTraineeByUsername(authenticatedUser.username(), authenticatedUser.password());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{username}/unassigned-trainers")
    public ResponseEntity<List<TrainerSummaryDto>> getUnassignedActiveTrainers(
            @PathVariable String username,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        List<Trainer> trainers = gymFacade.getUnassignedActiveTrainers(
                authenticatedUser.username(),
                authenticatedUser.password()
        );
        return ResponseEntity.ok(mapper.toTrainerSummaries(trainers));
    }

    @PutMapping(value = "/{username}/trainers", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<TrainerSummaryDto>> updateTraineeTrainers(
            @PathVariable String username,
            @Valid @RequestBody UpdateTraineeTrainersRequest request,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        Trainee updated = gymFacade.updateTraineeTrainersList(
                authenticatedUser.username(),
                authenticatedUser.password(),
                request.trainerUsernames()
        );
        return ResponseEntity.ok(mapper.toTrainerSummaries(updated.getTrainers()));
    }

    @GetMapping("/{username}/trainings")
    public ResponseEntity<List<TraineeTrainingResponse>> getTraineeTrainings(
            @PathVariable String username,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @RequestParam(required = false) String trainerName,
            @RequestParam(required = false) String trainingType,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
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