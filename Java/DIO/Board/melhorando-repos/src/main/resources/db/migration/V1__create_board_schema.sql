CREATE TABLE boards (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL
);

CREATE TABLE board_columns (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    board_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    sort_order INT NOT NULL,
    kind VARCHAR(7) NOT NULL,
    CONSTRAINT fk_columns_board FOREIGN KEY (board_id) REFERENCES boards (id) ON DELETE CASCADE,
    CONSTRAINT uq_columns_board_order UNIQUE (board_id, sort_order)
);

CREATE TABLE cards (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    board_id BIGINT NOT NULL,
    column_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    blocked BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_cards_board FOREIGN KEY (board_id) REFERENCES boards (id) ON DELETE CASCADE,
    CONSTRAINT fk_cards_column FOREIGN KEY (column_id) REFERENCES board_columns (id) ON DELETE CASCADE
);

CREATE TABLE blocks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    card_id BIGINT NOT NULL,
    blocked_at DATETIME(6) NOT NULL,
    block_reason VARCHAR(255) NOT NULL,
    unblocked_at DATETIME(6) NULL,
    unblock_reason VARCHAR(255) NULL,
    CONSTRAINT fk_blocks_card FOREIGN KEY (card_id) REFERENCES cards (id) ON DELETE CASCADE
);

CREATE TABLE card_movements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    card_id BIGINT NOT NULL,
    column_id BIGINT NOT NULL,
    entered_at DATETIME(6) NOT NULL,
    left_at DATETIME(6) NULL,
    CONSTRAINT fk_movements_card FOREIGN KEY (card_id) REFERENCES cards (id) ON DELETE CASCADE,
    CONSTRAINT fk_movements_column FOREIGN KEY (column_id) REFERENCES board_columns (id) ON DELETE CASCADE
);

CREATE INDEX ix_movements_card ON card_movements (card_id, left_at);
CREATE INDEX ix_blocks_card ON blocks (card_id, unblocked_at);
