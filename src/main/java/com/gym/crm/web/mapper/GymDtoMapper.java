package com.gym.crm.web.mapper;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.web.dto.request.TraineeRegistrationRequest;
import com.gym.crm.web.dto.request.TrainerRegistrationRequest;
import com.gym.crm.web.dto.request.UpdateTraineeProfileRequest;
import com.gym.crm.web.dto.request.UpdateTrainerProfileRequest;
import com.gym.crm.web.dto.response.RegistrationResponse;
import com.gym.crm.web.dto.response.TraineeProfileResponse;
import com.gym.crm.web.dto.response.TraineeSummaryDto;
import com.gym.crm.web.dto.response.TraineeTrainingResponse;
import com.gym.crm.web.dto.response.TrainerProfileResponse;
import com.gym.crm.web.dto.response.TrainerSummaryDto;
import com.gym.crm.web.dto.response.TrainerTrainingResponse;
import com.gym.crm.web.dto.response.TrainingTypeResponse;
import com.gym.crm.web.dto.response.UpdatedTraineeProfileResponse;
import com.gym.crm.web.dto.response.UpdatedTrainerProfileResponse;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Component
public class GymDtoMapper {

    public Trainee toTrainee(TraineeRegistrationRequest request) {
        User user = new User();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        return new Trainee(request.dateOfBirth(), request.address(), user);
    }

    public Trainee toTrainee(UpdateTraineeProfileRequest request) {
        User user = new User();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setActive(request.isActive());
        return new Trainee(request.dateOfBirth(), request.address(), user);
    }

    public Trainer toTrainer(TrainerRegistrationRequest request) {
        User user = new User();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());

        TrainingType specialization = new TrainingType();
        specialization.setTrainingTypeName(request.specialization());

        return new Trainer(specialization, user);
    }

    public Trainer toTrainer(UpdateTrainerProfileRequest request) {
        User user = new User();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setActive(request.isActive());
        return new Trainer(null, user);
    }

    public RegistrationResponse toRegistrationResponse(User user) {
        return new RegistrationResponse(user.getUsername(), user.getPassword());
    }

    public TraineeProfileResponse toTraineeProfileResponse(Trainee trainee) {
        User user = trainee.getUser();
        return new TraineeProfileResponse(
                user.getFirstName(),
                user.getLastName(),
                trainee.getDateOfBirth(),
                trainee.getAddress(),
                user.getActive(),
                toTrainerSummaries(trainee.getTrainers())
        );
    }

    public UpdatedTraineeProfileResponse toUpdatedTraineeProfileResponse(Trainee trainee) {
        User user = trainee.getUser();
        return new UpdatedTraineeProfileResponse(
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                trainee.getDateOfBirth(),
                trainee.getAddress(),
                user.getActive(),
                toTrainerSummaries(trainee.getTrainers())
        );
    }

    public TrainerProfileResponse toTrainerProfileResponse(Trainer trainer) {
        User user = trainer.getUser();
        return new TrainerProfileResponse(
                user.getFirstName(),
                user.getLastName(),
                trainer.getSpecialization().getTrainingTypeName(),
                user.getActive(),
                toTraineeSummaries(trainer.getTrainees())
        );
    }

    public UpdatedTrainerProfileResponse toUpdatedTrainerProfileResponse(Trainer trainer) {
        User user = trainer.getUser();
        return new UpdatedTrainerProfileResponse(
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                trainer.getSpecialization().getTrainingTypeName(),
                user.getActive(),
                toTraineeSummaries(trainer.getTrainees())
        );
    }

    public TrainerSummaryDto toTrainerSummary(Trainer trainer) {
        User user = trainer.getUser();
        return new TrainerSummaryDto(
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                trainer.getSpecialization().getTrainingTypeName()
        );
    }

    public List<TrainerSummaryDto> toTrainerSummaries(Collection<Trainer> trainers) {
        if (trainers == null || trainers.isEmpty()) {
            return List.of();
        }
        return trainers.stream()
                .map(this::toTrainerSummary)
                .sorted(Comparator.comparing(TrainerSummaryDto::username, Comparator.nullsLast(String::compareTo)))
                .toList();
    }

    public TraineeSummaryDto toTraineeSummary(Trainee trainee) {
        User user = trainee.getUser();
        return new TraineeSummaryDto(
                user.getUsername(),
                user.getFirstName(),
                user.getLastName()
        );
    }

    public List<TraineeSummaryDto> toTraineeSummaries(Collection<Trainee> trainees) {
        if (trainees == null || trainees.isEmpty()) {
            return List.of();
        }
        return trainees.stream()
                .map(this::toTraineeSummary)
                .sorted(Comparator.comparing(TraineeSummaryDto::username, Comparator.nullsLast(String::compareTo)))
                .toList();
    }

    public TraineeTrainingResponse toTraineeTrainingResponse(Training training) {
        User trainerUser = training.getTrainer().getUser();
        return new TraineeTrainingResponse(
                training.getTrainingName(),
                training.getTrainingDate(),
                training.getTrainingType().getTrainingTypeName(),
                training.getTrainingDuration(),
                formatFullName(trainerUser)
        );
    }

    public TrainerTrainingResponse toTrainerTrainingResponse(Training training) {
        User traineeUser = training.getTrainee().getUser();
        return new TrainerTrainingResponse(
                training.getTrainingName(),
                training.getTrainingDate(),
                training.getTrainingType().getTrainingTypeName(),
                training.getTrainingDuration(),
                formatFullName(traineeUser)
        );
    }

    public TrainingTypeResponse toTrainingTypeResponse(TrainingType trainingType) {
        return new TrainingTypeResponse(trainingType.getId(), trainingType.getTrainingTypeName());
    }

    private String formatFullName(User user) {
        return user.getFirstName() + " " + user.getLastName();
    }
}