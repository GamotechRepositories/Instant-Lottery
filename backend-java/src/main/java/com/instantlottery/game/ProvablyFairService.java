package com.instantlottery.game;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

@Service
public class ProvablyFairService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    public String generateServerSeed() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return HEX.formatHex(bytes);
    }

    public String computeSeedHash(String serverSeed, String periodNumber, GameModeCode gameMode) {
        String payload = serverSeed + ":" + periodNumber + ":" + gameMode.name();
        return sha256Hex(payload);
    }

    public int deriveResultNumber(String serverSeed, String periodNumber, GameModeCode gameMode) {
        String payload = "RESULT:" + serverSeed + ":" + periodNumber + ":" + gameMode.name();
        byte[] digest = sha256Bytes(payload);
        // Use first 4 bytes as unsigned 32-bit integer to avoid sign bias, then modulo 10
        long unsigned = ((digest[0] & 0xFFL) << 24)
                | ((digest[1] & 0xFFL) << 16)
                | ((digest[2] & 0xFFL) << 8)
                | (digest[3] & 0xFFL);
        return (int) (unsigned % 10);
    }

    public boolean verifyRound(String revealedServerSeed, String expectedHash, String periodNumber,
                               GameModeCode gameMode, Integer recordedResult) {
        if (revealedServerSeed == null || expectedHash == null || recordedResult == null) {
            return false;
        }
        String actualHash = computeSeedHash(revealedServerSeed, periodNumber, gameMode);
        if (!actualHash.equalsIgnoreCase(expectedHash)) {
            return false;
        }
        int derived = deriveResultNumber(revealedServerSeed, periodNumber, gameMode);
        return derived == recordedResult;
    }

    private String sha256Hex(String input) {
        return HEX.formatHex(sha256Bytes(input));
    }

    private byte[] sha256Bytes(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
