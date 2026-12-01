package com.instantlottery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.instantlottery.bet.BetItemRequest;
import com.instantlottery.bet.PlaceBetRequest;
import com.instantlottery.bet.SelectionType;
import com.instantlottery.game.GameMode;
import com.instantlottery.game.GameModeCode;
import com.instantlottery.game.GameModeRepository;
import com.instantlottery.round.Round;
import com.instantlottery.round.RoundService;
import com.instantlottery.round.RoundStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class LotteryIntegrationTest {

    @Container
    static MongoDBContainer mongodb = new MongoDBContainer("mongo:7.0");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongodb::getReplicaSetUrl);
        registry.add("spring.data.mongodb.database", () -> "instant_lottery_test");
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("app.jwt.secret", () -> "integration-test-jwt-secret-key-at-least-64-characters-long-123456");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameModeRepository gameModeRepository;

    @Autowired
    private RoundService roundService;

    @Test
    void fullBettingIdempotencySecurityAndRoundLifecycleTest() throws Exception {
        String regJson = """
                {"username":"testplayer","email":"testplayer@example.com","password":"Password123!"}
                """;
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        JsonNode regNode = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String playerToken = regNode.get("accessToken").asText();

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/wallet"))
                .andExpect(status().isUnauthorized());

        GameMode mode = gameModeRepository.findByCode(GameModeCode.LOTTERY_30S).orElseThrow();
        Round round = roundService.ensureActiveRoundForMode(mode);
        assertThat(round.getStatus()).isEqualTo(RoundStatus.OPEN);

        String clientBetId = "idem-" + UUID.randomUUID();
        PlaceBetRequest betReq = new PlaceBetRequest(
                round.getId(),
                clientBetId,
                List.of(
                        new BetItemRequest(SelectionType.GREEN, null, 1000L),
                        new BetItemRequest(SelectionType.NUMBER, 7, 500L)
                )
        );

        mockMvc.perform(post("/api/v1/bets/place")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(betReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalStakeMinor").value(1500))
                .andExpect(jsonPath("$.newBalanceMinor").value(8500));

        mockMvc.perform(post("/api/v1/bets/place")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(betReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.newBalanceMinor").value(8500));

        PlaceBetRequest tooLarge = new PlaceBetRequest(
                round.getId(),
                "idem-too-large-" + UUID.randomUUID(),
                List.of(new BetItemRequest(SelectionType.BIG, null, 20000L))
        );
        mockMvc.perform(post("/api/v1/bets/place")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tooLarge)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_BALANCE"));

        roundService.lockRound(round);
        roundService.settleRound(round);

        mockMvc.perform(get("/api/v1/game/rounds/" + round.getId() + "/verify"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.revealedServerSeed").isNotEmpty());
    }
}
