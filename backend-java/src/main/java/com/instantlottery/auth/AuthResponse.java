package com.instantlottery.auth;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        UserInfoResponse user
) {
}
