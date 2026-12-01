package com.instantlottery.auth;

import jakarta.validation.constraints.NotBlank;

public record LaunchSessionRequest(
        @NotBlank(message = "Launch token is required")
        String token,
        @NotBlank(message = "partner_code is required")
        String partnerCode,
        String gid,
        String gameCode,
        String username,
        String userId,
        String currency,
        String lang,
        String extsess,
        String closeUrl
) {
}
