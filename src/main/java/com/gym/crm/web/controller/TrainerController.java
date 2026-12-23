package com.gym.crm.web.controller;

import com.gym.crm.facade.GymFacade;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.web.auth.AuthenticatedUser;
import com.gym.crm.web.dto.request.TrainerRegistrationRequest;
import com.gym.crm.web.dto.request.UpdateTrainerProfileRequest;
import com.gym.crm.web.dto.response.RegistrationResponse;
import com.gym.crm.web.dto.response.TrainerProfileResponse;
import com.gym.crm.web.dto.response.TrainerTrainingResponse;
import com.gym.crm.web.dto.response.UpdatedTrainerProfileResponse;
import com.gym.crm.web.mapper.GymDtoMapper;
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
public class TrainerController {

    private final GymFacade gymFacade;
    private final GymDtoMapper mapper;

    public TrainerController(GymFacade gymFacade, GymDtoMapper mapper) {
        this.gymFacade = Objects.requireNonNull(gymFacade, "gymFacade must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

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

    @GetMapping("/{username}")
    public ResponseEntity<TrainerProfileResponse> getTrainerProfile(
            @PathVariable String username,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        Trainer trainer = gymFacade.getTrainerByUsername(authenticatedUser.username(), authenticatedUser.password());
        return ResponseEntity.ok(mapper.toTrainerProfileResponse(trainer));
    }

    @PutMapping(value = "/{username}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UpdatedTrainerProfileResponse> updateTrainerProfile(
            @PathVariable String username,
            @Valid @RequestBody UpdateTrainerProfileRequest request,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
        AuthorizationSupport.requireSelf(authenticatedUser, username);
        Trainer updated = gymFacade.updateTrainer(
                authenticatedUser.username(),
                authenticatedUser.password(),
                mapper.toTrainer(request)
        );
        return ResponseEntity.ok(mapper.toUpdatedTrainerProfileResponse(updated));
    }

    @GetMapping("/{username}/trainings")
    public ResponseEntity<List<TrainerTrainingResponse>> getTrainerTrainings(
            @PathVariable String username,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @RequestParam(required = false) String traineeName,
            @RequestAttribute(AuthenticatedUser.REQUEST_ATTRIBUTE) AuthenticatedUser authenticatedUser) {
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