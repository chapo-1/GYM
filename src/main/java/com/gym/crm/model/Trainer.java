package com.gym.crm.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.Objects;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Trainer {
    private Long id;
    private TrainingType specialization;
    private User user;

    public Trainer(Trainer other) {
        if (other != null) {
            this.id = other.id;
            this.specialization = other.specialization != null ? new TrainingType(other.specialization) : null;
            this.user = other.user != null ? new User(other.user) : null;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Trainer trainer)) return false;
        return Objects.equals(id, trainer.id)
                && Objects.equals(specialization, trainer.specialization)
                && Objects.equals(user, trainer.user);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, specialization, user);
    }
}