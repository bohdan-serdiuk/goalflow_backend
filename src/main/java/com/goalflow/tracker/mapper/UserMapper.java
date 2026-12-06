package com.goalflow.tracker.mapper;

import com.goalflow.tracker.dto.UserResponse;
import com.goalflow.tracker.entity.User;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getUsername(),
                Timestamps.millis(user.getCreatedAt()));
    }
}
