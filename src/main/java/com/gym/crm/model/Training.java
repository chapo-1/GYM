package com.gym.crm.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;
import java.util.Objects;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Training {
    private Long id;
    private Long traineeId;
    private Long trainerId;
    private String trainingName;
    private TrainingType trainingType;
    private LocalDate trainingDate;
    private Integer trainingDuration;

    public Training(Training other) {
        if (other != null) {
            this.id = other.id;
            this.traineeId = other.traineeId;
            this.trainerId = other.trainerId;
            this.trainingName = other.trainingName;
            this.trainingType = other.trainingType != null ? new TrainingType(other.trainingType) : null;
            this.trainingDate = other.trainingDate;
            this.trainingDuration = other.trainingDuration;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Training training)) return false;
        return Objects.equals(id, training.id)
                && Objects.equals(traineeId, training.traineeId)
                && Objects.equals(trainerId, training.trainerId)
                && Objects.equals(trainingName, training.trainingName)
                && Objects.equals(trainingType, training.trainingType)
                && Objects.equals(trainingDate, training.trainingDate)
                && Objects.equals(trainingDuration, training.trainingDuration);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, traineeId, trainerId, trainingName, trainingType, trainingDate, trainingDuration);
    }
}