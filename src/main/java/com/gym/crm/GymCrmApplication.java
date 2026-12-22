package com.gym.crm;

import com.gym.crm.config.AppConfig;
import com.gym.crm.facade.GymFacade;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.LocalDate;
import java.util.List;

@Slf4j
public class GymCrmApplication {

    public static void main(String[] args) {
        log.info("Starting Gym CRM JPA/Hibernate module");

        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(AppConfig.class)) {
            GymFacade facade = context.getBean(GymFacade.class);

            Trainee trainee = facade.createTrainee(new Trainee(
                    LocalDate.of(2000, 5, 10),
                    "99 Elm Road",
                    new User("John", "Smith", null, null, Boolean.TRUE)
            ));
            String traineeUsername = trainee.getUser().getUsername();
            String traineePassword = trainee.getUser().getPassword();

            Trainer primaryTrainer = facade.createTrainer(new Trainer(
                    new TrainingType(null, "stretching"),
                    new User("Liam", "Stone", null, null, Boolean.TRUE)
            ));
            String trainerUsername = primaryTrainer.getUser().getUsername();
            String trainerPassword = primaryTrainer.getUser().getPassword();

            Trainer secondaryTrainer = facade.createTrainer(new Trainer(
                    new TrainingType(null, "yoga"),
                    new User("Maya", "Brooks", null, null, Boolean.TRUE)
            ));
            String secondaryTrainerUsername = secondaryTrainer.getUser().getUsername();

            log.info("Registered trainee='{}', trainers=['{}', '{}']",
                    traineeUsername, trainerUsername, secondaryTrainerUsername);

            log.info("Trainee auth valid={}, Trainer auth valid={}",
                    facade.authenticateTrainee(traineeUsername, traineePassword),
                    facade.authenticateTrainer(trainerUsername, trainerPassword));

            Trainee loadedTrainee = facade.getTraineeByUsername(traineeUsername, traineePassword);
            Trainer loadedTrainer = facade.getTrainerByUsername(trainerUsername, trainerPassword);
            log.info("Loaded profiles: traineeId={}, trainerId={}, specialization='{}'",
                    loadedTrainee.getId(), loadedTrainer.getId(), loadedTrainer.getSpecialization().getTrainingTypeName());

            String updatedTraineePassword = "NewTraineePass#2026";
            facade.changeTraineePassword(traineeUsername, traineePassword, updatedTraineePassword);
            traineePassword = updatedTraineePassword;

            String updatedTrainerPassword = "NewTrainerPass#2026";
            facade.changeTrainerPassword(trainerUsername, trainerPassword, updatedTrainerPassword);
            trainerPassword = updatedTrainerPassword;

            facade.updateTrainee(traineeUsername, traineePassword, new Trainee(
                    LocalDate.of(2000, 5, 10),
                    "101 Maple Avenue",
                    new User("Jonathan", "Smith", null, null, Boolean.TRUE)
            ));
            facade.updateTrainer(trainerUsername, trainerPassword, new Trainer(
                    null,
                    new User("Liam", "Stone-Updated", null, null, Boolean.TRUE)
            ));

            facade.deactivateTrainee(traineeUsername, traineePassword);
            facade.activateTrainee(traineeUsername, traineePassword);
            facade.deactivateTrainer(trainerUsername, trainerPassword);
            facade.activateTrainer(trainerUsername, trainerPassword);

            List<Trainer> unassignedBefore = facade.getUnassignedActiveTrainers(traineeUsername, traineePassword);
            log.info("Unassigned active trainers before assignment: {}", unassignedBefore.size());

            Trainee withTrainers = facade.updateTraineeTrainersList(
                    traineeUsername, traineePassword, List.of(trainerUsername));
            List<Trainer> unassignedAfter = facade.getUnassignedActiveTrainers(traineeUsername, traineePassword);
            log.info("Assigned trainers count={}, unassigned active count after={}",
                    withTrainers.getTrainers().size(), unassignedAfter.size());

            LocalDate sessionDate = LocalDate.of(2026, 2, 1);
            Training training = facade.addTraining(
                    traineeUsername,
                    traineePassword,
                    traineeUsername,
                    trainerUsername,
                    "Mobility Flow",
                    "stretching",
                    sessionDate,
                    45
            );
            log.info("Added training id={}, name='{}'", training.getId(), training.getTrainingName());

            List<Training> traineeLogs = facade.getTraineeTrainings(
                    traineeUsername,
                    traineePassword,
                    sessionDate.minusDays(1),
                    sessionDate.plusDays(1),
                    "Liam",
                    "stretching"
            );
            List<Training> trainerLogs = facade.getTrainerTrainings(
                    trainerUsername,
                    trainerPassword,
                    sessionDate.minusDays(1),
                    sessionDate.plusDays(1),
                    "Jonathan"
            );
            log.info("Filtered logs: traineeMatches={}, trainerMatches={}",
                    traineeLogs.size(), trainerLogs.size());

            facade.deleteTraineeByUsername(traineeUsername, traineePassword);
            Trainer survivingTrainer = facade.getTrainerByUsername(trainerUsername, trainerPassword);
            log.info("Cascade delete complete; traineeAuthAfterDelete={}, trainerStillExists={}",
                    facade.authenticateTrainee(traineeUsername, traineePassword),
                    survivingTrainer.getId() != null);

            log.info("Gym CRM JPA/Hibernate demo completed successfully");
        }
    }
}