DROP VIEW IF EXISTS current_skater_season_stats;
DROP VIEW IF EXISTS current_goalie_season_stats;

DROP TABLE IF EXISTS skater_statistics;
DROP TABLE IF EXISTS goalie_statistics;

DROP INDEX IF EXISTS idx_players_player_id;

ALTER TABLE players
    DROP COLUMN IF EXISTS active,
    DROP COLUMN IF EXISTS rookie;
