CREATE TABLE games (
    game_id BIGINT PRIMARY KEY,
    season_id INT NOT NULL REFERENCES seasons(id),
    game_date TIMESTAMPTZ,
    home_team_id INT NOT NULL REFERENCES teams(id),
    visiting_team_id INT NOT NULL REFERENCES teams(id),
    home_goals INT NOT NULL,
    visiting_goals INT NOT NULL,
    summary_json JSONB NOT NULL,
    imported_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE game_player_statistics (
    game_id BIGINT NOT NULL REFERENCES games(game_id) ON DELETE CASCADE,
    player_id VARCHAR(50) NOT NULL REFERENCES players(player_id),
    team_id INT NOT NULL REFERENCES teams(id),
    is_goalie BOOLEAN NOT NULL,
    goals INT NOT NULL DEFAULT 0,
    assists INT NOT NULL DEFAULT 0,
    points INT NOT NULL DEFAULT 0,
    shots INT NOT NULL DEFAULT 0,
    plus_minus INT NOT NULL DEFAULT 0,
    penalty_minutes INT NOT NULL DEFAULT 0,
    hits INT NOT NULL DEFAULT 0,
    blocked_shots INT NOT NULL DEFAULT 0,
    faceoff_attempts INT NOT NULL DEFAULT 0,
    faceoff_wins INT NOT NULL DEFAULT 0,
    saves INT NOT NULL DEFAULT 0,
    shots_against INT NOT NULL DEFAULT 0,
    goals_against INT NOT NULL DEFAULT 0,
    ice_time_seconds INT NOT NULL DEFAULT 0,
    goalie_result VARCHAR(3),
    PRIMARY KEY (game_id, player_id, team_id, is_goalie)
);

CREATE INDEX idx_games_season ON games(season_id);
CREATE INDEX idx_game_player_statistics_team ON game_player_statistics(team_id, is_goalie);
CREATE INDEX idx_game_player_statistics_player ON game_player_statistics(player_id);
