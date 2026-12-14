-- Every Cardmarket product (productId) becomes its own card row. One set + number can have several
-- versions (V.1, V.2, ...) with their own rarity, so (konami_set, konami_number) is no longer a key.
-- The language belongs to the sold or bought item, not to the card.

-- 1. card: surrogate key, version, product_id unique
ALTER TABLE card
    DROP PRIMARY KEY,
    ADD COLUMN id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY FIRST,
    ADD COLUMN version VARCHAR(255) NULL AFTER konami_number;

-- The version is the "V.n" of the "(V.n - <rarity>)" group of the stored description, NULL without one.
UPDATE card
SET version = REGEXP_SUBSTR(complete_description, '(?<=\\()V\\.[0-9]+(?= - )');

ALTER TABLE card
    ADD CONSTRAINT uk_card_product_id UNIQUE (product_id),
    ADD INDEX idx_card_konami_set_number (konami_set, konami_number);

-- 2. order_item: card_id and language, filled from the card the item points to today
ALTER TABLE order_item
    ADD COLUMN card_id  BIGINT       NULL,
    ADD COLUMN language VARCHAR(255) NULL;

UPDATE order_item oi
    JOIN card c ON c.konami_set = oi.card_id_konami_set
        AND c.konami_number = oi.card_id_konami_number
SET oi.card_id  = c.id,
    oi.language = c.language;

-- Fails when an item points to no card, instead of losing the item.
ALTER TABLE order_item
    MODIFY card_id BIGINT NOT NULL,
    MODIFY language VARCHAR(255) NOT NULL,
    ADD CONSTRAINT fk_order_item_card FOREIGN KEY (card_id) REFERENCES card (id),
    DROP COLUMN card_id_konami_set,
    DROP COLUMN card_id_konami_number;

-- 3. purchase_item: same as order_item
ALTER TABLE purchase_item
    ADD COLUMN card_id  BIGINT       NULL,
    ADD COLUMN language VARCHAR(255) NULL;

UPDATE purchase_item pi
    JOIN card c ON c.konami_set = pi.card_id_konami_set
        AND c.konami_number = pi.card_id_konami_number
SET pi.card_id  = c.id,
    pi.language = c.language;

ALTER TABLE purchase_item
    MODIFY card_id BIGINT NOT NULL,
    MODIFY language VARCHAR(255) NOT NULL,
    ADD CONSTRAINT fk_purchase_item_card FOREIGN KEY (card_id) REFERENCES card (id),
    DROP COLUMN card_id_konami_set,
    DROP COLUMN card_id_konami_number;

-- 4. the language now lives on the items only
ALTER TABLE card
    DROP COLUMN language;
