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

@Slf4j
public class GymCrmApplication {

    public static void main(String[] args) {
        log.info("Starting Gym CRM Spring Core module");

        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(AppConfig.class)) {
            GymFacade facade = context.getBean(GymFacade.class);

            log.info("Loaded seed data: {} trainees, {} trainers, {} trainings",
                    facade.getAllTrainees().size(),
                    facade.getAllTrainers().size(),
                    facade.getAllTrainings().size());

            User duplicateNameUser = new User(null, "John", "Smith", null, null, true);
            Trainee createdTrainee = facade.createTrainee(
                    new Trainee(null, LocalDate.of(2000, 5, 10), "99 Elm Road", duplicateNameUser));
            log.info("Demo created trainee id={}, username={}",
                    createdTrainee.getId(), createdTrainee.getUser().getUsername());

            User trainerUser = new User(null, "Liam", "Stone", null, null, true);
            Trainer createdTrainer = facade.createTrainer(
                    new Trainer(null, new TrainingType(3L, "stretching"), trainerUser));
            log.info("Demo created trainer id={}, username={}",
                    createdTrainer.getId(), createdTrainer.getUser().getUsername());

            Training createdTraining = facade.createTraining(new Training(
                    null,
                    createdTrainee.getId(),
                    createdTrainer.getId(),
                    "Mobility Flow",
                    new TrainingType(3L, "stretching"),
                    LocalDate.of(2026, 2, 1),
                    30
            ));
            log.info("Demo created training id={}, name='{}'",
                    createdTraining.getId(), createdTraining.getTrainingName());

            facade.deleteTrainee(createdTrainee.getId());
            log.info("Gym CRM demo completed successfully");
        }
    }
}