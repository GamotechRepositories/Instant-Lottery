-- Seed the four official game modes
INSERT INTO game_modes (code, display_name, round_duration_seconds, betting_close_offset_seconds, active) VALUES
    ('LOTTERY_30S', 'Lottery 30s', 30, 5, TRUE),
    ('LOTTERY_1M', 'Lottery 1Min', 60, 5, TRUE),
    ('LOTTERY_3M', 'Lottery 3Min', 180, 5, TRUE),
    ('LOTTERY_5M', 'Lottery 5Min', 300, 5, TRUE)
ON CONFLICT (code) DO NOTHING;

-- Seed initial game configuration version
INSERT INTO game_config_versions (effective_from, config_json, created_by)
VALUES (
    NOW(),
    '{
      "minBetMinor": 10,
      "maxBetMinor": 50000,
      "maxWinPerRoundMinor": 500000,
      "maintenanceMode": false,
      "multipliers": {
        "GREEN_STANDARD": 1.96,
        "GREEN_FIVE": 1.47,
        "RED_STANDARD": 1.96,
        "RED_ZERO": 1.47,
        "VIOLET": 4.41,
        "NUMBER": 8.82,
        "BIG": 1.96,
        "SMALL": 1.96
      }
    }',
    NULL
);
