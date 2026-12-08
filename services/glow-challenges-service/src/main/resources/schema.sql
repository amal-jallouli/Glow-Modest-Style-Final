CREATE TABLE IF NOT EXISTS challenges (
 id VARCHAR(80) PRIMARY KEY, title VARCHAR(160) NOT NULL, description TEXT NOT NULL,
 category VARCHAR(50) NOT NULL, target INTEGER NOT NULL CHECK(target>0),
 points_reward INTEGER NOT NULL CHECK(points_reward>=0), start_date DATE NOT NULL,
 end_date DATE NOT NULL, badge_name VARCHAR(100), active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE IF NOT EXISTS participations (
 user_id VARCHAR(100) NOT NULL, challenge_id VARCHAR(80) NOT NULL REFERENCES challenges(id),
 progress INTEGER NOT NULL DEFAULT 0, completed BOOLEAN NOT NULL DEFAULT FALSE,
 proof_note TEXT, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(user_id,challenge_id)
);
CREATE TABLE IF NOT EXISTS user_rewards (
 user_id VARCHAR(100) PRIMARY KEY, points INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS user_badges (
 user_id VARCHAR(100) NOT NULL, badge_name VARCHAR(100) NOT NULL,
 unlocked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, UNIQUE(user_id,badge_name)
);
CREATE TABLE IF NOT EXISTS challenge_users (
 user_id VARCHAR(100) PRIMARY KEY, display_name VARCHAR(120) NOT NULL
);

-- Photos justificatives des participations aux défis
CREATE TABLE IF NOT EXISTS participation_photos (
    photo_id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(100) NOT NULL,
    challenge_id VARCHAR(80) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(80) NOT NULL,
    file_size INTEGER NOT NULL
        CHECK (file_size > 0 AND file_size <= 8388608),
    photo_data BYTEA NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id, challenge_id)
        REFERENCES participations(user_id, challenge_id)
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_participation_photos_user_challenge
ON participation_photos(user_id, challenge_id, photo_id DESC);


-- Coupons product-specific issued once when a user completes a weekly challenge.
CREATE TABLE IF NOT EXISTS user_promo_coupons (
    coupon_id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(100) NOT NULL,
    challenge_id VARCHAR(80) NOT NULL REFERENCES challenges(id),
    coupon_code VARCHAR(60) NOT NULL UNIQUE,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(160) NOT NULL,
    partner_slug VARCHAR(80) NOT NULL,
    discount_percent INTEGER NOT NULL CHECK (discount_percent BETWEEN 1 AND 80),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    UNIQUE(user_id, challenge_id)
);

CREATE INDEX IF NOT EXISTS idx_user_promo_coupons_user_active
ON user_promo_coupons(user_id, expires_at DESC);

-- Only new AI-approved evidence counts towards an unfinished challenge.
ALTER TABLE participation_photos ADD COLUMN IF NOT EXISTS ai_verified BOOLEAN NOT NULL DEFAULT FALSE;
