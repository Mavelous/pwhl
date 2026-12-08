# PWHL Player Statistics Database Schema

## Overview
Game summaries are the source of truth for player statistics. `games` stores the imported final
summary (including its original JSON), while `game_player_statistics` stores normalized player
lines. Wikipedia season totals are calculated from those per-game rows at read time.

Migration V5 removes the unused cumulative `skater_statistics` and `goalie_statistics` tables and
their views. Current season totals are derived from game-level records.

## Game-level tables

### `games`
- **Purpose**: One completed game per HockeyTech game ID
- **Key Columns**: `game_id`, `season_id` (references `seasons.id`), `game_date`,
  `home_team_id` and `visiting_team_id` (reference `teams.id`), score, `summary_json`, `imported_at`
- **Updates**: Re-importing a game replaces its summary and player lines in one transaction

### `game_player_statistics`
- **Purpose**: One player's statistics for one game and team
- **Key Columns**: `game_id`, `player_id`, `team_id` (references `teams.id`), `is_goalie`
- **Statistics**: Skater scoring, shots, plus/minus, penalties, hits, blocks and faceoffs; goalie
  saves, shots against, goals against, playing time and game result. Penalty counts, game-winning
  goals and overtime goals are recorded from the summary's event logs for milestone reporting.
- **Constraints**: Composite primary key prevents duplicate player lines for a game

## Tables

### Reference Tables

#### `teams`
- **Purpose**: PWHL team reference data
- **Key Columns**: `id`, `team_number`, `short_name`, `full_name`, `top_color`, `bottom_color`
- **Teams**: Boston (BOS), Minnesota (MIN), Montreal (MTL), New York (NYC), Ottawa (OTT), Toronto (TOR), Seattle (SEA), Vancouver (VAN), Detroit Clutch (DET), Hamilton Havoc (HAM), Vegas Vanguards (VGS), San Jose Sea Lions (SAN)

#### `seasons`
- **Purpose**: Season reference data
- **Key Columns**: `id`, `season_id`, `title`, `season_type`
- **Coverage**: Season IDs used by the application's `Season` enum

#### `players`
- **Purpose**: Core player information
- **Key Columns**: `id`, `player_id` (unique), `name`, `position`
- **Timestamp Columns**: `created_at`, `updated_at`
- **Use**: Central registry of all players in the system

## Migration History

- **V1**: Reference tables and cumulative player-statistics schema
- **V2**: Adds the 2026 playoffs season
- **V3**: Adds 2026–27 season and team reference rows
- **V4**: Adds game-level summary and player-statistics tables with surrogate reference keys
- **V5**: Removes unused cumulative statistics tables and views
- **V6**: Restores overtime and shootout goalie results from stored game summaries
- **V7**: Adds penalty, game-winning-goal and overtime-goal counts to game player statistics
- **V8**: Updates expansion team names
