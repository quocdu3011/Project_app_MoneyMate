package com.example.moneymate.data.mapper;

import com.example.moneymate.data.local.database.entity.GoalEntity;
import com.example.moneymate.domain.model.Goal;

public class GoalMapper {
    public static Goal toDomain(GoalEntity e) {
        return new Goal(e.getId(), e.getName(), e.getTargetAmount(), e.getSavedAmount(),
                e.getDeadline(), e.getCreatedAt());
    }

    public static GoalEntity toEntity(Goal d) {
        GoalEntity e = new GoalEntity();
        e.setId(d.getId());
        e.setName(d.getName());
        e.setTargetAmount(d.getTargetAmount());
        e.setSavedAmount(d.getSavedAmount());
        e.setDeadline(d.getDeadline());
        e.setCreatedAt(d.getCreatedAt());
        return e;
    }
}
