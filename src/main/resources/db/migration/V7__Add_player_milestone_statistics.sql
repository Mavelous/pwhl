ALTER TABLE game_player_statistics
    ADD COLUMN penalties INT NOT NULL DEFAULT 0,
    ADD COLUMN game_winning_goals INT NOT NULL DEFAULT 0,
    ADD COLUMN overtime_goals INT NOT NULL DEFAULT 0;

WITH event_counts AS (
    SELECT
        games.game_id,
        goal->'scoredBy'->>'id' AS player_id,
        0 AS penalties,
        COUNT(*) FILTER (
            WHERE goal->'properties'->>'isGameWinningGoal' = '1'
        )::INT AS game_winning_goals,
        COUNT(*) FILTER (
            WHERE CASE
                WHEN period->'info'->>'id' ~ '^[0-9]+$'
                    THEN (period->'info'->>'id')::INT > 3
                ELSE FALSE
            END
        )::INT AS overtime_goals
    FROM games
    CROSS JOIN LATERAL jsonb_array_elements(
        COALESCE(games.summary_json->'periods', '[]'::jsonb)
    ) AS period
    CROSS JOIN LATERAL jsonb_array_elements(
        COALESCE(period->'goals', '[]'::jsonb)
    ) AS goal
    GROUP BY games.game_id, goal->'scoredBy'->>'id'

    UNION ALL

    SELECT
        games.game_id,
        penalty->'takenBy'->>'id' AS player_id,
        COUNT(*)::INT AS penalties,
        0 AS game_winning_goals,
        0 AS overtime_goals
    FROM games
    CROSS JOIN LATERAL jsonb_array_elements(
        COALESCE(games.summary_json->'periods', '[]'::jsonb)
    ) AS period
    CROSS JOIN LATERAL jsonb_array_elements(
        COALESCE(period->'penalties', '[]'::jsonb)
    ) AS penalty
    WHERE (penalty->>'isBench') IS DISTINCT FROM 'true'
        AND penalty->'takenBy'->>'id' IS NOT NULL
    GROUP BY games.game_id, penalty->'takenBy'->>'id'
),
aggregated_counts AS (
    SELECT
        game_id,
        player_id,
        SUM(penalties)::INT AS penalties,
        SUM(game_winning_goals)::INT AS game_winning_goals,
        SUM(overtime_goals)::INT AS overtime_goals
    FROM event_counts
    WHERE player_id IS NOT NULL
    GROUP BY game_id, player_id
)
UPDATE game_player_statistics AS statistics
SET penalties = counts.penalties,
    game_winning_goals = counts.game_winning_goals,
    overtime_goals = counts.overtime_goals
FROM aggregated_counts AS counts
WHERE statistics.game_id = counts.game_id
    AND statistics.player_id = counts.player_id;
