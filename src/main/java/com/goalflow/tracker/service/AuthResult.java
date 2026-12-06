package com.goalflow.tracker.service;

import com.goalflow.tracker.dto.UserResponse;

public record AuthResult(UserResponse user, String accessToken, String refreshToken) {
}
