package com.gym.crm.web.mapper;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.web.dto.request.ChangePasswordRequest;
import com.gym.crm.web.dto.request.LoginRequest;
import com.gym.crm.web.dto.request.TraineeRegistrationRequest;
import com.gym.crm.web.dto.request.TrainerRegistrationRequest;
import com.gym.crm.web.dto.request.UpdateTraineeProfileRequest;
import com.gym.crm.web.dto.request.UpdateTrainerProfileRequest;
import com.gym.crm.web.dto.response.RegistrationResponse;
import com.gym.crm.web.dto.response.TraineeProfileResponse;
import com.gym.crm.web.dto.response.TraineeTrainingResponse;
import com.gym.crm.web.dto.response.TrainerProfileResponse;
import com.gym.crm.web.dto.response.TrainerTrainingResponse;
import com.gym.crm.web.dto.response.TrainingTypeResponse;
import com.gym.crm.web.dto.response.UpdatedTraineeProfileResponse;
import com.gym.crm.web.dto.response.UpdatedTrainerProfileResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GymDtoMapperTest {

    private final GymDtoMapper mapper = new GymDtoMapper();

    @Test
    void mapsTraineeRequestsToEntities() {
        LocalDate dob = LocalDate.of(1998, 4, 12);

        Trainee created = mapper.toTrainee(new TraineeRegistrationRequest("John", "Doe", dob, "123 Main"));
        assertEquals("John", created.getUser().getFirstName());
        assertEquals("Doe", created.getUser().getLastName());
        assertEquals(dob, created.getDateOfBirth());
        assertEquals("123 Main", created.getAddress());

        Trainee updated = mapper.toTrainee(new UpdateTraineeProfileRequest("John", "Updated", dob, "456 Oak", false));
        assertEquals("Updated", updated.getUser().getLastName());
        assertFalse(updated.getUser().getActive());
        assertEquals("456 Oak", updated.getAddress());
    }

    @Test
    void mapsTrainerRequestsToEntities() {
        Trainer created = mapper.toTrainer(new TrainerRegistrationRequest("Alex", "Taylor", "yoga"));
        assertEquals("Alex", created.getUser().getFirstName());
        assertEquals("Taylor", created.getUser().getLastName());
        assertEquals("yoga", created.getSpecialization().getTrainingTypeName());

        Trainer updated = mapper.toTrainer(new UpdateTrainerProfileRequest("Alex", "New", true));
        assertEquals("New", updated.getUser().getLastName());
        assertTrue(updated.getUser().getActive());
        assertNull(updated.getSpecialization());
    }

    @Test
    void mapsProfilesAndSortsNestedSummariesByUsername() {
        TrainingType yoga = new TrainingType(1L, "yoga");
        TrainingType fitness = new TrainingType(2L, "fitness");

        User traineeUser = new User("John", "Doe", "John.Doe", "secret", true);
        Trainee trainee = new Trainee(LocalDate.of(1995, 1, 10), "Tbilisi", traineeUser);

        Trainer trainerZ = new Trainer(yoga, new User("Zoe", "Smith", "Zoe.Smith", "passZ", true));
        Trainer trainerA = new Trainer(fitness, new User("Alex", "Brown", "Alex.Brown", "passA", true));
        trainee.addTrainer(trainerZ);
        trainee.addTrainer(trainerA);

        TraineeProfileResponse profile = mapper.toTraineeProfileResponse(trainee);
        assertEquals("John", profile.firstName());
        assertEquals(List.of("Alex.Brown", "Zoe.Smith"),
                profile.trainers().stream().map(t -> t.username()).toList());

        UpdatedTraineeProfileResponse updatedProfile = mapper.toUpdatedTraineeProfileResponse(trainee);
        assertEquals("John.Doe", updatedProfile.username());
        assertEquals(2, updatedProfile.trainers().size());

        TrainerProfileResponse trainerProfile = mapper.toTrainerProfileResponse(trainerA);
        assertEquals("fitness", trainerProfile.specialization());
        assertEquals(1, trainerProfile.trainees().size());
        assertEquals("John.Doe", trainerProfile.trainees().getFirst().username());

        UpdatedTrainerProfileResponse updatedTrainerProfile = mapper.toUpdatedTrainerProfileResponse(trainerA);
        assertEquals("Alex.Brown", updatedTrainerProfile.username());
        assertEquals("fitness", updatedTrainerProfile.specialization());
    }

    @Test
    void mapsTrainingsTypesAndMasksSensitiveDtoToStrings() {
        TrainingType yoga = new TrainingType(3L, "yoga");
        Trainee trainee = new Trainee(null, null, new User("John", "Doe", "John.Doe", "s1", true));
        Trainer trainer = new Trainer(yoga, new User("Maya", "Lin", "Maya.Lin", "s2", true));
        Training training = new Training(trainee, trainer, "Morning Flow", yoga, LocalDate.of(2026, 6, 1), 60);

        TraineeTrainingResponse traineeTraining = mapper.toTraineeTrainingResponse(training);
        assertEquals("Maya Lin", traineeTraining.trainerName());
        assertEquals("yoga", traineeTraining.trainingType());
        assertEquals(60, traineeTraining.trainingDuration());

        TrainerTrainingResponse trainerTraining = mapper.toTrainerTrainingResponse(training);
        assertEquals("John Doe", trainerTraining.traineeName());

        TrainingTypeResponse typeResponse = mapper.toTrainingTypeResponse(yoga);
        assertEquals(3L, typeResponse.id());
        assertEquals("yoga", typeResponse.trainingType());

        RegistrationResponse reg = mapper.toRegistrationResponse(trainee.getUser());
        assertFalse(reg.toString().contains("s1"));
        assertFalse(new LoginRequest("John.Doe", "rawSecret").toString().contains("rawSecret"));
        assertFalse(new ChangePasswordRequest("John.Doe", "oldSec", "newSec").toString().contains("oldSec"));
        assertFalse(new ChangePasswordRequest("John.Doe", "oldSec", "newSec").toString().contains("newSec"));
    }

    @Test
    void handlesEmptyCollectionsGracefully() {
        assertEquals(List.of(), mapper.toTrainerSummaries(null));
        assertEquals(List.of(), mapper.toTrainerSummaries(List.of()));
        assertEquals(List.of(), mapper.toTraineeSummaries(null));
        assertEquals(List.of(), mapper.toTraineeSummaries(List.of()));
    }
}