package com.gym.crm.web.controller;

import com.gym.crm.facade.GymFacade;
import com.gym.crm.web.auth.AuthenticatedUser;
import com.gym.crm.web.dto.request.AddTrainingRequest;
import com.gym.crm.web.dto.response.TrainingTypeResponse;
import com.gym.crm.web.mapper.GymDtoMapper;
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
public class TrainingController {

    private final GymFacade gymFacade;
    private final GymDtoMapper mapper;

    public TrainingController(GymFacade gymFacade, GymDtoMapper mapper) {
        this.gymFacade = Objects.requireNonNull(gymFacade, "gymFacade must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    @PostMapping(value = "/trainings", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> addTraining(
            @Valid @RequestBody AddTrainingRequest request,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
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

    @GetMapping("/training-types")
    public ResponseEntity<List<TrainingTypeResponse>> getTrainingTypes(
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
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