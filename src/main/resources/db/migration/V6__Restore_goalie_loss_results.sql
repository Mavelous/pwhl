WITH goalie_log_results AS (
    SELECT
        games.game_id,
        goalie_log_entry->'info'->>'id' AS player_id,
        goalie_log_entry->>'result' AS goalie_result
    FROM games
    CROSS JOIN LATERAL jsonb_array_elements(
        COALESCE(games.summary_json #> '{homeTeam,goalieLog}', '[]'::jsonb)
    ) AS goalie_log_entry

    UNION ALL

    SELECT
        games.game_id,
        goalie_log_entry->'info'->>'id' AS player_id,
        goalie_log_entry->>'result' AS goalie_result
    FROM games
    CROSS JOIN LATERAL jsonb_array_elements(
        COALESCE(games.summary_json #> '{visitingTeam,goalieLog}', '[]'::jsonb)
    ) AS goalie_log_entry
),
ranked_goalie_results AS (
    SELECT DISTINCT ON (game_id, player_id)
        game_id,
        player_id,
        goalie_result
    FROM goalie_log_results
    WHERE goalie_result IN ('W', 'L', 'OTL', 'SOL')
    ORDER BY
        game_id,
        player_id,
        CASE goalie_result
            WHEN 'OTL' THEN 1
            WHEN 'SOL' THEN 2
            WHEN 'W' THEN 3
            WHEN 'L' THEN 4
        END
)
UPDATE game_player_statistics AS statistics
SET goalie_result = ranked.goalie_result
FROM ranked_goalie_results AS ranked
WHERE statistics.game_id = ranked.game_id
    AND statistics.player_id = ranked.player_id
    AND statistics.is_goalie = TRUE
    AND statistics.goalie_result IS DISTINCT FROM ranked.goalie_result;
