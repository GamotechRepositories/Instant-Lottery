package com.instantlottery.game;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "game_modes")
public class GameMode {

    @Id
    private String id;

    @Indexed(unique = true)
    private GameModeCode code;

    private String displayName;

    private int roundDurationSeconds;

    private int bettingCloseOffsetSeconds;

    private boolean active = true;

    private long minBetMinor = 10L;

    private long maxBetPerSelectionMinor = 50_000L;

    private long maxTotalBetPerUserPerRoundMinor = 200_000L;

    private long maxPayoutPerUserPerRoundMinor = 500_000L;

    private long maxPayoutPerRoundMinor = 5_000_000L;

    private String maintenanceMessage;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public GameModeCode getCode() { return code; }
    public void setCode(GameModeCode code) { this.code = code; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public int getRoundDurationSeconds() { return roundDurationSeconds; }
    public void setRoundDurationSeconds(int roundDurationSeconds) { this.roundDurationSeconds = roundDurationSeconds; }
    public int getBettingCloseOffsetSeconds() { return bettingCloseOffsetSeconds; }
    public void setBettingCloseOffsetSeconds(int bettingCloseOffsetSeconds) { this.bettingCloseOffsetSeconds = bettingCloseOffsetSeconds; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public long getMinBetMinor() { return minBetMinor; }
    public void setMinBetMinor(long minBetMinor) { this.minBetMinor = minBetMinor; }
    public long getMaxBetPerSelectionMinor() { return maxBetPerSelectionMinor; }
    public void setMaxBetPerSelectionMinor(long maxBetPerSelectionMinor) { this.maxBetPerSelectionMinor = maxBetPerSelectionMinor; }
    public long getMaxTotalBetPerUserPerRoundMinor() { return maxTotalBetPerUserPerRoundMinor; }
    public void setMaxTotalBetPerUserPerRoundMinor(long maxTotalBetPerUserPerRoundMinor) { this.maxTotalBetPerUserPerRoundMinor = maxTotalBetPerUserPerRoundMinor; }
    public long getMaxPayoutPerUserPerRoundMinor() { return maxPayoutPerUserPerRoundMinor; }
    public void setMaxPayoutPerUserPerRoundMinor(long maxPayoutPerUserPerRoundMinor) { this.maxPayoutPerUserPerRoundMinor = maxPayoutPerUserPerRoundMinor; }
    public long getMaxPayoutPerRoundMinor() { return maxPayoutPerRoundMinor; }
    public void setMaxPayoutPerRoundMinor(long maxPayoutPerRoundMinor) { this.maxPayoutPerRoundMinor = maxPayoutPerRoundMinor; }
    public String getMaintenanceMessage() { return maintenanceMessage; }
    public void setMaintenanceMessage(String maintenanceMessage) { this.maintenanceMessage = maintenanceMessage; }
}
