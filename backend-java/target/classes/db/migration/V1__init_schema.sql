CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. users
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'SUSPENDED'))
);

-- 2. wallets
CREATE TABLE wallets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    available_balance_minor BIGINT NOT NULL DEFAULT 0,
    currency VARCHAR(16) NOT NULL DEFAULT 'CREDITS',
    version BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_wallets_non_negative CHECK (available_balance_minor >= 0)
);

-- 3. wallet_transactions
CREATE TABLE wallet_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wallet_id UUID NOT NULL REFERENCES wallets(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(30) NOT NULL,
    amount_minor BIGINT NOT NULL,
    balance_after_minor BIGINT NOT NULL,
    reference_id VARCHAR(120),
    idempotency_key VARCHAR(160) UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_wallet_tx_type CHECK (type IN ('DEMO_CREDIT', 'BET_DEBIT', 'BET_REFUND', 'WIN_CREDIT')),
    CONSTRAINT chk_wallet_tx_balance_non_negative CHECK (balance_after_minor >= 0)
);

CREATE INDEX idx_wallet_tx_user_created ON wallet_transactions(user_id, created_at DESC);
CREATE INDEX idx_wallet_tx_wallet_created ON wallet_transactions(wallet_id, created_at DESC);

-- 4. game_modes
CREATE TABLE game_modes (
    id SERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    display_name VARCHAR(60) NOT NULL,
    round_duration_seconds INT NOT NULL,
    betting_close_offset_seconds INT NOT NULL DEFAULT 5,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_game_mode_durations CHECK (round_duration_seconds > betting_close_offset_seconds AND betting_close_offset_seconds > 0)
);

-- 5. rounds
CREATE TABLE rounds (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    game_mode VARCHAR(30) NOT NULL REFERENCES game_modes(code),
    period_number VARCHAR(40) NOT NULL,
    opens_at TIMESTAMPTZ NOT NULL,
    betting_closes_at TIMESTAMPTZ NOT NULL,
    settles_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    result_number INT,
    server_seed_hash VARCHAR(64) NOT NULL,
    revealed_server_seed VARCHAR(128),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    settled_at TIMESTAMPTZ,
    CONSTRAINT uq_rounds_mode_period UNIQUE (game_mode, period_number),
    CONSTRAINT chk_rounds_status CHECK (status IN ('OPEN', 'LOCKED', 'SETTLED', 'CANCELLED')),
    CONSTRAINT chk_rounds_result_number CHECK (result_number IS NULL OR (result_number >= 0 AND result_number <= 9))
);

CREATE INDEX idx_rounds_mode_status ON rounds(game_mode, status);
CREATE INDEX idx_rounds_mode_opens ON rounds(game_mode, opens_at DESC);

-- 6. bets
CREATE TABLE bets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    round_id UUID NOT NULL REFERENCES rounds(id) ON DELETE CASCADE,
    selection_type VARCHAR(20) NOT NULL,
    selected_number INT,
    stake_minor BIGINT NOT NULL,
    multiplier NUMERIC(6, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    payout_minor BIGINT NOT NULL DEFAULT 0,
    client_bet_id VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    settled_at TIMESTAMPTZ,
    CONSTRAINT chk_bets_selection_type CHECK (selection_type IN ('GREEN', 'RED', 'VIOLET', 'NUMBER', 'BIG', 'SMALL')),
    CONSTRAINT chk_bets_selected_number CHECK (selected_number IS NULL OR (selected_number >= 0 AND selected_number <= 9)),
    CONSTRAINT chk_bets_stake_positive CHECK (stake_minor > 0),
    CONSTRAINT chk_bets_status CHECK (status IN ('PENDING', 'WON', 'LOST', 'REFUNDED'))
);

CREATE INDEX idx_bets_user_created ON bets(user_id, created_at DESC);
CREATE INDEX idx_bets_round_status ON bets(round_id, status);
CREATE INDEX idx_bets_user_client_bet ON bets(user_id, client_bet_id);

-- 7. game_config_versions
CREATE TABLE game_config_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    effective_from TIMESTAMPTZ NOT NULL,
    config_json TEXT NOT NULL,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_game_config_effective ON game_config_versions(effective_from DESC);

-- 8. audit_logs
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_id UUID REFERENCES users(id),
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(120),
    previous_data TEXT,
    new_data TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_created ON audit_logs(created_at DESC);
