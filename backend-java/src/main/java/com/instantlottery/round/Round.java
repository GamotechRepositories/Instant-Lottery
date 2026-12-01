package com.instantlottery.round;

import com.instantlottery.game.GameModeCode;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "rounds")
@CompoundIndexes({
        @CompoundIndex(name = "uq_rounds_mode_period", def = "{'gameMode': 1, 'periodNumber': 1}", unique = true),
        @CompoundIndex(name = "idx_rounds_mode_status", def = "{'gameMode': 1, 'status': 1, 'opensAt': -1}")
})
public class Round {

    @Id
    private UUID id = UUID.randomUUID();

    private GameModeCode gameMode;

    private String periodNumber;

    private Instant opensAt;

    private Instant bettingClosesAt;

    private Instant settlesAt;

    private RoundStatus status = RoundStatus.OPEN;

    private Integer resultNumber;

    private String serverSeedHash;

    private String revealedServerSeed;

    private Instant createdAt = Instant.now();

    private Instant settledAt;

    private boolean markedForReview = false;

    private String reviewNote;

    private UUID reviewedBy;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public GameModeCode getGameMode() { return gameMode; }
    public void setGameMode(GameModeCode gameMode) { this.gameMode = gameMode; }
    public String getPeriodNumber() { return periodNumber; }
    public void setPeriodNumber(String periodNumber) { this.periodNumber = periodNumber; }
    public Instant getOpensAt() { return opensAt; }
    public void setOpensAt(Instant opensAt) { this.opensAt = opensAt; }
    public Instant getBettingClosesAt() { return bettingClosesAt; }
    public void setBettingClosesAt(Instant bettingClosesAt) { this.bettingClosesAt = bettingClosesAt; }
    public Instant getSettlesAt() { return settlesAt; }
    public void setSettlesAt(Instant settlesAt) { this.settlesAt = settlesAt; }
    public RoundStatus getStatus() { return status; }
    public void setStatus(RoundStatus status) { this.status = status; }
    public Integer getResultNumber() { return resultNumber; }
    public void setResultNumber(Integer resultNumber) { this.resultNumber = resultNumber; }
    public String getServerSeedHash() { return serverSeedHash; }
    public void setServerSeedHash(String serverSeedHash) { this.serverSeedHash = serverSeedHash; }
    public String getRevealedServerSeed() { return revealedServerSeed; }
    public void setRevealedServerSeed(String revealedServerSeed) { this.revealedServerSeed = revealedServerSeed; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getSettledAt() { return settledAt; }
    public void setSettledAt(Instant settledAt) { this.settledAt = settledAt; }
    public boolean isMarkedForReview() { return markedForReview; }
    public void setMarkedForReview(boolean markedForReview) { this.markedForReview = markedForReview; }
    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
    public UUID getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(UUID reviewedBy) { this.reviewedBy = reviewedBy; }
}
