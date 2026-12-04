package us.mavelo.persistence

import us.mavelo.pwhl.GameSummary
import us.mavelo.pwhl.json.goalie.GoalieRow
import us.mavelo.pwhl.json.skater.PrintableSkaterStats
import java.sql.Connection
import java.util.Locale

class GameSummaryRepository(private val connectionProvider: () -> Connection) {
    fun save(summary: GameSummary) {
        connectionProvider().use { connection ->
            connection.autoCommit = false
            try {
                connection.prepareStatement(
                    """
                    INSERT INTO games (
                        game_id, season_id, game_date, home_team_id, visiting_team_id,
                        home_goals, visiting_goals, summary_json
                    )
                    SELECT ?, seasons.id, ?::timestamptz, home.id, visiting.id, ?, ?, ?::jsonb
                    FROM seasons
                    JOIN teams home ON home.team_number = ?
                    JOIN teams visiting ON visiting.team_number = ?
                    WHERE seasons.season_id = ?
                    ON CONFLICT (game_id) DO UPDATE SET
                        season_id = EXCLUDED.season_id,
                        game_date = EXCLUDED.game_date,
                        home_team_id = EXCLUDED.home_team_id,
                        visiting_team_id = EXCLUDED.visiting_team_id,
                        home_goals = EXCLUDED.home_goals,
                        visiting_goals = EXCLUDED.visiting_goals,
                        summary_json = EXCLUDED.summary_json,
                        imported_at = CURRENT_TIMESTAMP
                    """.trimIndent()
                ).use { statement ->
                    statement.setLong(1, summary.gameId)
                    statement.setString(2, summary.gameDate)
                    statement.setInt(3, summary.homeGoals)
                    statement.setInt(4, summary.visitingGoals)
                    statement.setString(5, summary.rawJson)
                    statement.setInt(6, summary.homeTeamNumber)
                    statement.setInt(7, summary.visitingTeamNumber)
                    statement.setInt(8, summary.seasonId)
                    check(statement.executeUpdate() == 1) {
                        "Could not store game ${summary.gameId}: team or season reference is missing"
                    }
                }
                connection.prepareStatement("DELETE FROM game_player_statistics WHERE game_id = ?").use {
                    it.setLong(1, summary.gameId)
                    it.executeUpdate()
                }

                summary.players.forEach { player ->
                    connection.prepareStatement(
                        """
                        INSERT INTO players (player_id, name, position)
                        VALUES (?, ?, ?)
                        ON CONFLICT (player_id) DO UPDATE SET
                            name = EXCLUDED.name,
                            position = COALESCE(EXCLUDED.position, players.position)
                        """.trimIndent()
                    ).use {
                        it.setString(1, player.playerId)
                        it.setString(2, player.name)
                        it.setString(3, player.position)
                        it.executeUpdate()
                    }
                    connection.prepareStatement(
                        """
                        INSERT INTO game_player_statistics (
                            game_id, player_id, team_id, is_goalie, goals, assists, points,
                            shots, plus_minus, penalty_minutes, hits, blocked_shots,
                            faceoff_attempts, faceoff_wins, saves, shots_against, goals_against,
                            ice_time_seconds, goalie_result
                        )
                        SELECT ?, ?, teams.id, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
                        FROM teams
                        WHERE teams.team_number = ?
                        """.trimIndent()
                    ).use {
                        it.setLong(1, summary.gameId)
                        it.setString(2, player.playerId)
                        it.setBoolean(3, player.isGoalie)
                        it.setInt(4, player.goals)
                        it.setInt(5, player.assists)
                        it.setInt(6, player.points)
                        it.setInt(7, player.shots)
                        it.setInt(8, player.plusMinus)
                        it.setInt(9, player.penaltyMinutes)
                        it.setInt(10, player.hits)
                        it.setInt(11, player.blockedShots)
                        it.setInt(12, player.faceoffAttempts)
                        it.setInt(13, player.faceoffWins)
                        it.setInt(14, player.saves)
                        it.setInt(15, player.shotsAgainst)
                        it.setInt(16, player.goalsAgainst)
                        it.setInt(17, player.iceTimeSeconds)
                        it.setString(18, player.goalieResult)
                        it.setInt(19, player.teamNumber)
                        check(it.executeUpdate() == 1) {
                            "Could not store player ${player.playerId} for game ${summary.gameId}: team reference is missing"
                        }
                    }
                }
                connection.commit()
            } catch (exception: Exception) {
                connection.rollback()
                throw exception
            }
        }
    }

    fun loadSkaters(teamNumber: Int, seasonId: Int): List<PrintableSkaterStats> =
        connectionProvider().use { connection ->
            connection.prepareStatement(
                """
                SELECT p.name, COUNT(*) AS games_played, SUM(gps.goals) AS goals,
                    SUM(gps.assists) AS assists, SUM(gps.points) AS points,
                    SUM(gps.shots) AS shots, SUM(gps.plus_minus) AS plus_minus,
                    SUM(gps.penalty_minutes) AS penalty_minutes
                FROM game_player_statistics gps
                JOIN players p ON p.player_id = gps.player_id
                JOIN games g ON g.game_id = gps.game_id
                JOIN teams t ON t.id = gps.team_id
                JOIN seasons s ON s.id = g.season_id
                WHERE t.team_number = ? AND s.season_id = ? AND gps.is_goalie = FALSE
                GROUP BY p.player_id, p.name
                ORDER BY SUM(gps.points) DESC, SUM(gps.goals) DESC, p.name
                """.trimIndent()
            ).use { statement ->
                statement.setInt(1, teamNumber)
                statement.setInt(2, seasonId)
                statement.executeQuery().use { rows ->
                    buildList {
                        while (rows.next()) {
                            add(
                                PrintableSkaterStats(
                                    name = rows.getString("name"),
                                    gamesPlayed = rows.getInt("games_played").toString(),
                                    goals = rows.getInt("goals").toString(),
                                    assists = rows.getInt("assists").toString(),
                                    points = rows.getInt("points").toString(),
                                    shots = rows.getInt("shots").toString(),
                                    plusMinus = rows.getInt("plus_minus").toString(),
                                    penaltyMinutes = rows.getInt("penalty_minutes").toString()
                                )
                            )
                        }
                    }
                }
            }
        }

    fun loadGoalies(teamNumber: Int, seasonId: Int): List<GoalieRow> =
        connectionProvider().use { connection ->
            connection.prepareStatement(
                """
                SELECT p.name, COUNT(*) FILTER (WHERE gps.ice_time_seconds > 0) AS games_played,
                    SUM(gps.ice_time_seconds) AS ice_time_seconds,
                    COUNT(*) FILTER (WHERE gps.goalie_result = 'W') AS wins,
                    COUNT(*) FILTER (WHERE gps.goalie_result = 'L') AS losses,
                    COUNT(*) FILTER (WHERE gps.goalie_result = 'OTL') AS ot_losses,
                    COUNT(*) FILTER (WHERE gps.goalie_result = 'SOL') AS shootout_losses,
                    SUM(gps.goals_against) AS goals_against, SUM(gps.shots_against) AS shots,
                    SUM(gps.saves) AS saves, SUM(gps.goals) AS goals,
                    SUM(gps.assists) AS assists, SUM(gps.penalty_minutes) AS penalty_minutes,
                    COUNT(*) FILTER (
                        WHERE gps.ice_time_seconds > 0 AND gps.goals_against = 0
                    ) AS shutouts
                FROM game_player_statistics gps
                JOIN players p ON p.player_id = gps.player_id
                JOIN games g ON g.game_id = gps.game_id
                JOIN teams t ON t.id = gps.team_id
                JOIN seasons s ON s.id = g.season_id
                WHERE t.team_number = ? AND s.season_id = ? AND gps.is_goalie = TRUE
                    AND gps.ice_time_seconds > 0
                GROUP BY p.player_id, p.name
                ORDER BY COUNT(*) FILTER (WHERE gps.goalie_result = 'W') DESC, p.name
                """.trimIndent()
            ).use { statement ->
                statement.setInt(1, teamNumber)
                statement.setInt(2, seasonId)
                statement.executeQuery().use { rows ->
                    buildList {
                        while (rows.next()) {
                            val seconds = rows.getInt("ice_time_seconds")
                            val shots = rows.getInt("shots")
                            val saves = rows.getInt("saves")
                            val goalsAgainst = rows.getInt("goals_against")
                            add(
                                GoalieRow(
                                    name = rows.getString("name"),
                                    gamesPlayed = rows.getInt("games_played").toString(),
                                    minutesPlayed = seconds.toMinutesAndSeconds(),
                                    wins = rows.getInt("wins").toString(),
                                    losses = rows.getInt("losses").toString(),
                                    otLosses = rows.getInt("ot_losses").toString(),
                                    shootoutLosses = rows.getInt("shootout_losses").toString(),
                                    goalsAgainst = goalsAgainst.toString(),
                                    goalsAgainstAverage = if (seconds == 0) "0.00" else
                                        String.format(Locale.US, "%.2f", goalsAgainst * 3600.0 / seconds),
                                    shots = shots.toString(),
                                    savePercentage = if (shots == 0) "0.000" else
                                        String.format(Locale.US, "%.3f", saves.toDouble() / shots),
                                    shutouts = rows.getInt("shutouts").toString(),
                                    goals = rows.getInt("goals").toString(),
                                    assists = rows.getInt("assists").toString(),
                                    penaltyMinutes = rows.getInt("penalty_minutes").toString()
                                )
                            )
                        }
                    }
                }
            }
        }

    private fun Int.toMinutesAndSeconds(): String = "${this / 60}:${(this % 60).toString().padStart(2, '0')}"
}
