package com.instantlottery.auth;

import com.instantlottery.user.User;
import com.instantlottery.user.UserRole;
import com.instantlottery.user.UserStatus;

import java.time.Instant;
import java.util.UUID;

public record UserInfoResponse(
        UUID id,
        String username,
        String email,
        UserRole role,
        UserStatus status,
        Instant createdAt
) {
    public static UserInfoResponse from(User user) {
        return new UserInfoResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }
}
