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
}
