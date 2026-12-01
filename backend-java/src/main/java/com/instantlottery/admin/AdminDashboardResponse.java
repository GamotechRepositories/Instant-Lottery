package com.instantlottery.admin;

public record AdminDashboardResponse(
        long activeUsers,
        long totalBetsToday,
        long totalStakedTodayMinor,
        long totalPayoutsTodayMinor,
        long gameMarginTodayMinor,
        long activeRounds,
        boolean maintenanceMode
) {
}
