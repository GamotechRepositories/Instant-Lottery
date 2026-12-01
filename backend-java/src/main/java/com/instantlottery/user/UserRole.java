package com.instantlottery.user;

public enum UserRole {
    USER,
    ADMIN,
    SUPER_ADMIN,
    GAME_MANAGER,
    FINANCE_ADMIN,
    SUPPORT_ADMIN,
    ANALYST,
    VIEWER;

    public boolean isAdminRole() {
        return this != USER;
    }
}
