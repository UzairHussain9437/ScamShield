CREATE TABLE analysis_history (
    analysis_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    input_type VARCHAR(20) NOT NULL DEFAULT 'TEXT',
    extracted_text TEXT NOT NULL,
    risk_level VARCHAR(10) NOT NULL,
    score INT NOT NULL,
    verdict VARCHAR(30) NOT NULL,
    category VARCHAR(100) NULL,
    indicators LONGTEXT NOT NULL,
    advice TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (analysis_id),
    CONSTRAINT fk_analysis_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    INDEX idx_analysis_user_created (user_id, created_at DESC, analysis_id DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
