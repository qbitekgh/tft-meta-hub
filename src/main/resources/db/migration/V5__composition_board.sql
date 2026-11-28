-- Owner's changes after the first version: Fast 9 play style, unit positions on the board and a cover champion.

ALTER TABLE composition DROP CONSTRAINT composition_play_style_check;
ALTER TABLE composition ADD CONSTRAINT composition_play_style_check
    CHECK (play_style IN ('FAST_8', 'FAST_9', 'REROLL_1_COST', 'REROLL_2_COST', 'REROLL_3_COST', 'FLEX'));

-- Position on the 4 x 7 hex board as seen in the game: row 0 is the front line, row 3 the back line.
ALTER TABLE composition_unit ADD COLUMN board_row INTEGER;
ALTER TABLE composition_unit ADD COLUMN board_column INTEGER;

-- Units saved before this migration have no position: they get the back line first, in their old order.
UPDATE composition_unit SET board_row = 3 - slot / 7, board_column = slot % 7;

ALTER TABLE composition_unit ALTER COLUMN board_row SET NOT NULL;
ALTER TABLE composition_unit ALTER COLUMN board_column SET NOT NULL;
ALTER TABLE composition_unit ADD CONSTRAINT composition_unit_board_row_check CHECK (board_row BETWEEN 0 AND 3);
ALTER TABLE composition_unit ADD CONSTRAINT composition_unit_board_column_check CHECK (board_column BETWEEN 0 AND 6);

-- One unit per hex. Deferred to the end of the transaction: when a composition is saved, Hibernate inserts the
-- new units before it deletes the old ones, so for a moment two rows may hold the same hex.
ALTER TABLE composition_unit ADD CONSTRAINT uq_composition_unit_board_position
    UNIQUE (composition_id, board_row, board_column) DEFERRABLE INITIALLY DEFERRED;

-- The unit whose portrait is the big picture of the composition card. Exactly one per composition
-- (checked by the domain model).
ALTER TABLE composition_unit ADD COLUMN cover BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE composition_unit unit
SET cover = TRUE
WHERE unit.id = (SELECT first.id
                 FROM composition_unit first
                 WHERE first.composition_id = unit.composition_id
                 ORDER BY first.carry DESC, first.slot
                 LIMIT 1);
