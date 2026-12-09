package us.mavelo.persistence

import us.mavelo.pwhl.GameSummary
import us.mavelo.pwhl.GoaltendingLeader
import us.mavelo.pwhl.GamePlayerMilestoneStats
import us.mavelo.pwhl.PlayerMilestone
import us.mavelo.pwhl.PlayerMilestoneCalculator
import us.mavelo.pwhl.ScoringLeader
import us.mavelo.pwhl.TeamAttendance
import us.mavelo.pwhl.json.goalie.GoalieRow
import us.mavelo.pwhl.json.skater.PrintableSkaterStats
import java.sql.Connection
import java.time.LocalDate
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
							ice_time_seconds, goalie_result, penalties, game_winning_goals, overtime_goals
						)
						SELECT ?, ?, teams.id, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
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
						it.setInt(19, player.penalties)
						it.setInt(20, player.gameWinningGoals)
						it.setInt(21, player.overtimeGoals)
						it.setInt(22, player.teamNumber)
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

	fun loadScoringLeaders(seasonId: Int): List<ScoringLeader> =
			connectionProvider().use { connection ->
				connection.prepareStatement(
						"""
				WITH scoring_totals AS (
					SELECT p.player_id, p.name,
						STRING_AGG(DISTINCT t.short_name, '/' ORDER BY t.short_name) AS teams,
						COUNT(*) AS games_played, SUM(gps.goals) AS goals,
						SUM(gps.assists) AS assists, SUM(gps.points) AS points,
						SUM(gps.plus_minus) AS plus_minus,
						SUM(gps.penalty_minutes) AS penalty_minutes
					FROM game_player_statistics gps
					JOIN players p ON p.player_id = gps.player_id
					JOIN games g ON g.game_id = gps.game_id
					JOIN teams t ON t.id = gps.team_id
					JOIN seasons s ON s.id = g.season_id
					WHERE s.season_id = ? AND gps.is_goalie = FALSE
					GROUP BY p.player_id, p.name
				),
				ranked_scoring AS (
					SELECT scoring_totals.*,
						RANK() OVER (ORDER BY points DESC, goals DESC, assists DESC) AS scoring_rank
					FROM scoring_totals
				)
				SELECT *
				FROM ranked_scoring
				WHERE scoring_rank <= 10
				ORDER BY points DESC, goals DESC, assists DESC, name
				""".trimIndent()
				).use { statement ->
					statement.setInt(1, seasonId)
					statement.executeQuery().use { rows ->
						buildList {
							while (rows.next()) {
								add(
										ScoringLeader(
												name = rows.getString("name"),
												teams = rows.getString("teams"),
												gamesPlayed = rows.getInt("games_played"),
												goals = rows.getInt("goals"),
												assists = rows.getInt("assists"),
												points = rows.getInt("points"),
												plusMinus = rows.getInt("plus_minus"),
												penaltyMinutes = rows.getInt("penalty_minutes")
										)
								)
							}
						}
					}
				}
			}

	fun loadGoaltendingLeaders(seasonId: Int): List<GoaltendingLeader> =
			connectionProvider().use { connection ->
				connection.prepareStatement(
						"""
				WITH goalie_totals AS (
					SELECT p.player_id, p.name,
						STRING_AGG(DISTINCT t.short_name, '/' ORDER BY t.short_name) AS teams,
						COUNT(*) AS games_played,
						COUNT(*) FILTER (WHERE gps.goalie_result = 'W') AS wins,
						COUNT(*) FILTER (WHERE gps.goalie_result = 'L') AS losses,
						COUNT(*) FILTER (WHERE gps.goalie_result = 'OTL') AS overtime_losses,
						SUM(gps.ice_time_seconds) AS ice_time_seconds,
						SUM(gps.goals_against) AS goals_against,
						SUM(gps.shots_against) AS shots_against,
						SUM(gps.saves) AS saves,
						COUNT(*) FILTER (WHERE gps.goals_against = 0) AS shutouts
					FROM game_player_statistics gps
					JOIN players p ON p.player_id = gps.player_id
					JOIN games g ON g.game_id = gps.game_id
					JOIN teams t ON t.id = gps.team_id
					JOIN seasons s ON s.id = g.season_id
					WHERE s.season_id = ? AND gps.is_goalie = TRUE AND gps.ice_time_seconds > 0
					GROUP BY p.player_id, p.name
				),
				ranked_goalies AS (
					SELECT goalie_totals.*,
						RANK() OVER (
							ORDER BY goals_against::NUMERIC / ice_time_seconds,
								COALESCE(saves::NUMERIC / NULLIF(shots_against, 0), 0) DESC,
								wins DESC, games_played
						) AS goalie_rank
					FROM goalie_totals
				)
				SELECT *
				FROM ranked_goalies
				WHERE goalie_rank <= 5
				ORDER BY goals_against::NUMERIC / ice_time_seconds,
					COALESCE(saves::NUMERIC / NULLIF(shots_against, 0), 0) DESC,
					wins DESC, games_played, name
				""".trimIndent()
				).use { statement ->
					statement.setInt(1, seasonId)
					statement.executeQuery().use { rows ->
						buildList {
							while (rows.next()) {
								val seconds = rows.getLong("ice_time_seconds")
								val goalsAgainst = rows.getInt("goals_against")
								val shotsAgainst = rows.getInt("shots_against")
								val saves = rows.getInt("saves")
								add(
										GoaltendingLeader(
												name = rows.getString("name"),
												teams = rows.getString("teams"),
												gamesPlayed = rows.getInt("games_played"),
												timeOnIce = seconds.toMinutesAndSeconds(),
												wins = rows.getInt("wins"),
												losses = rows.getInt("losses"),
												overtimeLosses = rows.getInt("overtime_losses"),
												goalsAgainst = goalsAgainst,
												shutouts = rows.getInt("shutouts"),
												savePercentage = if (shotsAgainst == 0) "0.000" else
													String.format(Locale.US, "%.3f", saves.toDouble() / shotsAgainst),
												goalsAgainstAverage = if (seconds == 0L) "0.00" else
													String.format(Locale.US, "%.2f", goalsAgainst * 3600.0 / seconds)
										)
								)
							}
						}
					}
				}
			}

	fun loadAttendance(seasonId: Int): List<TeamAttendance> =
			connectionProvider().use { connection ->
				connection.prepareStatement(
						"""
				WITH game_attendance AS (
					SELECT g.home_team_id AS team_id, g.game_date, g.game_id,
						NULLIF(
							REGEXP_REPLACE(
								COALESCE(
									g.summary_json #>> '{details,attendance}',
									g.summary_json #>> '{details,Attendance}',
									g.summary_json #>> '{details,attendanceNumber}'
								),
								'[^0-9]', '', 'g'
							),
							''
						)::BIGINT AS attendance
					FROM games g
					JOIN seasons s ON s.id = g.season_id
					WHERE s.season_id = ?
				)
				SELECT t.short_name, COUNT(*) AS games_played,
					SUM(ga.attendance) AS total_attendance,
					ROUND(AVG(ga.attendance))::BIGINT AS average_attendance,
					STRING_AGG(ga.attendance::TEXT, '|' ORDER BY ga.game_date, ga.game_id) AS attendance_values
				FROM game_attendance ga
				JOIN teams t ON t.id = ga.team_id
				WHERE ga.attendance IS NOT NULL
				GROUP BY t.team_number, t.short_name
				ORDER BY ROUND(AVG(ga.attendance)) DESC, t.team_number
				""".trimIndent()
				).use { statement ->
					statement.setInt(1, seasonId)
					statement.executeQuery().use { rows ->
						buildList {
							while (rows.next()) {
								add(
										TeamAttendance(
												team = rows.getString("short_name"),
												gamesPlayed = rows.getInt("games_played"),
												totalAttendance = rows.getLong("total_attendance"),
												averageAttendance = rows.getLong("average_attendance"),
												attendanceValues = rows.getString("attendance_values")
														.split('|')
														.map(String::toLong)
										)
								)
							}
						}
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

	fun loadMilestones(teamNumber: Int, seasonId: Int): List<PlayerMilestone> =
			connectionProvider().use { connection ->
				connection.prepareStatement(
						"""
				WITH requested_players AS (
					SELECT DISTINCT current_statistics.player_id
					FROM game_player_statistics current_statistics
					JOIN games current_game ON current_game.game_id = current_statistics.game_id
					JOIN seasons current_season ON current_season.id = current_game.season_id
					JOIN teams current_team ON current_team.id = current_statistics.team_id
					WHERE current_team.team_number = ? AND current_season.season_id = ?
				)
				SELECT g.game_id, s.season_id, s.season_type,
					LEFT(g.summary_json #>> '{details,GameDateISO8601}', 10) AS local_game_date,
					t.team_number,
					p.player_id, p.name, gps.is_goalie, gps.ice_time_seconds, gps.goals,
					gps.assists, gps.penalties, gps.game_winning_goals, gps.overtime_goals,
					gps.goalie_result, gps.goals_against
				FROM game_player_statistics gps
				JOIN players p ON p.player_id = gps.player_id
				JOIN games g ON g.game_id = gps.game_id
				JOIN teams t ON t.id = gps.team_id
				JOIN seasons s ON s.id = g.season_id
				WHERE s.season_id <= ?
					AND gps.player_id IN (SELECT player_id FROM requested_players)
				ORDER BY g.game_date, g.game_id, p.player_id
				""".trimIndent()
				).use { statement ->
					statement.setInt(1, teamNumber)
					statement.setInt(2, seasonId)
					statement.setInt(3, seasonId)
					statement.executeQuery().use { rows ->
						val stats = buildList {
							while (rows.next()) {
								val gameDate = rows.getString("local_game_date")?.let(LocalDate::parse)
										?: error("Game ${rows.getLong("game_id")} is missing its date")
								add(
										GamePlayerMilestoneStats(
												gameId = rows.getLong("game_id"),
												seasonId = rows.getInt("season_id"),
												seasonType = rows.getString("season_type"),
												gameDate = gameDate,
												teamNumber = rows.getInt("team_number"),
												playerId = rows.getString("player_id"),
												playerName = rows.getString("name"),
												isGoalie = rows.getBoolean("is_goalie"),
												iceTimeSeconds = rows.getInt("ice_time_seconds"),
												goals = rows.getInt("goals"),
												assists = rows.getInt("assists"),
												penalties = rows.getInt("penalties"),
												gameWinningGoals = rows.getInt("game_winning_goals"),
												overtimeGoals = rows.getInt("overtime_goals"),
												goalieResult = rows.getString("goalie_result"),
												goalsAgainst = rows.getInt("goals_against")
										)
								)
							}
						}
						PlayerMilestoneCalculator().calculate(stats, teamNumber, seasonId)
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

	private fun Int.toMinutesAndSeconds(): String = toLong().toMinutesAndSeconds()

	private fun Long.toMinutesAndSeconds(): String = "${this / 60}:${(this % 60).toString().padStart(2, '0')}"
}
