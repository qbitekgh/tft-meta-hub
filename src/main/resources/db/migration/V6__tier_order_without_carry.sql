-- Owner's second round of changes.

-- The "carry" marker is gone: the composition picture (cover) already says which unit matters most.
ALTER TABLE composition_unit DROP COLUMN carry;

-- Positions inside a tier are now managed by the application (drag and drop) and always run 1, 2, 3, ...
-- Before, the admin typed them in, so there may be gaps or two compositions with the same number:
-- renumber every tier of every tier list in its current order.
UPDATE composition
SET position = numbered.new_position
FROM (SELECT id,
             ROW_NUMBER() OVER (PARTITION BY tier_list_id, tier ORDER BY position, id) AS new_position
      FROM composition) numbered
WHERE numbered.id = composition.id;
