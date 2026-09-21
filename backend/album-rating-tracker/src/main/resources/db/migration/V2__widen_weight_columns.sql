ALTER TABLE scoring_weights
    ALTER COLUMN songwriting_weight TYPE DECIMAL(5,2),
    ALTER COLUMN production_weight TYPE DECIMAL(5,2),
    ALTER COLUMN cohesion_weight TYPE DECIMAL(5,2),
    ALTER COLUMN tracklist_weight TYPE DECIMAL(5,2),
    ALTER COLUMN replay_value_weight TYPE DECIMAL(5,2),
    ALTER COLUMN emotional_impact_weight TYPE DECIMAL(5,2);
