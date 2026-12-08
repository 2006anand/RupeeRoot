ALTER TABLE savings_goals
    ADD COLUMN goal_type VARCHAR(30) DEFAULT 'OTHER';

UPDATE savings_goals
SET goal_type = 'OTHER'
WHERE goal_type IS NULL;

CREATE INDEX idx_goals_user_type ON savings_goals (user_id, goal_type);
