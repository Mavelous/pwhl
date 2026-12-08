package us.mavelo.persistence

import us.mavelo.pwhl.GamePlayerSummary
import us.mavelo.pwhl.GameSummary
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy
import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet
import kotlin.test.*

class GameSummaryRepositoryTest {
	@Test
	fun loadScoringLeadersAggregatesPlayersAcrossTeamsAndSeason() {
		val database = FakeDatabase(
				queryRows = listOf(
						mapOf(
								"name" to "Skater One",
								"teams" to "BOS/MIN",
								"games_played" to 4,
								"goals" to 3,
								"assists" to 5,
								"points" to 8,
								"plus_minus" to 2,
								"penalty_minutes" to 6
						)
				)
		)

		val leader = GameSummaryRepository(database::connection).loadScoringLeaders(10).single()

		assertEquals("Skater One", leader.name)
		assertEquals("BOS/MIN", leader.teams)
		assertEquals(4, leader.gamesPlayed)
		assertEquals(3, leader.goals)
		assertEquals(5, leader.assists)
		assertEquals(8, leader.points)
		assertEquals(2, leader.plusMinus)
		assertEquals(6, leader.penaltyMinutes)
		val query = database.statements.single()
		assertEquals(mapOf<Int, Any?>(1 to 10), query.parameters)
		assertTrue(query.sql.contains("RANK() OVER (ORDER BY points DESC, goals DESC, assists DESC)"))
		assertTrue(query.sql.contains("WHERE scoring_rank <= 10"))
		assertTrue(query.sql.contains("ORDER BY points DESC, goals DESC, assists DESC"))
	}

	@Test
	fun loadGoaltendingLeadersCalculatesRatesAndSeparatesLossTypes() {
		val database = FakeDatabase(
				queryRows = listOf(
						mapOf(
								"name" to "Goalie One",
								"teams" to "SEA",
								"games_played" to 2,
								"wins" to 1,
								"losses" to 0,
								"overtime_losses" to 1,
								"ice_time_seconds" to 3661,
								"goals_against" to 2,
								"shots_against" to 30,
								"saves" to 28,
								"shutouts" to 1
						)
				)
		)

		val leader = GameSummaryRepository(database::connection).loadGoaltendingLeaders(10).single()

		assertEquals("Goalie One", leader.name)
		assertEquals("SEA", leader.teams)
		assertEquals(2, leader.gamesPlayed)
		assertEquals("61:01", leader.timeOnIce)
		assertEquals(1, leader.wins)
		assertEquals(0, leader.losses)
		assertEquals(1, leader.overtimeLosses)
		assertEquals(2, leader.goalsAgainst)
		assertEquals(1, leader.shutouts)
		assertEquals("1.97", leader.goalsAgainstAverage)
		assertEquals("0.933", leader.savePercentage)
		val query = database.statements.single()
		assertTrue(query.sql.contains("WHERE goalie_rank <= 5"))
		assertTrue(query.sql.contains("ORDER BY goals_against::NUMERIC / ice_time_seconds"))
		assertTrue(query.sql.contains("wins DESC, games_played"))
	}

	@Test
	fun loadAttendanceMapsHomeGameAttendanceAndBindsSeason() {
		val database = FakeDatabase(
				queryRows = listOf(
						mapOf(
								"short_name" to "BOS",
								"games_played" to 2,
								"total_attendance" to 18000L,
								"average_attendance" to 9000L,
								"attendance_values" to "8000|10000"
						)
				)
		)

		val attendance = GameSummaryRepository(database::connection).loadAttendance(10).single()

		assertEquals("BOS", attendance.team)
		assertEquals(2, attendance.gamesPlayed)
		assertEquals(18000L, attendance.totalAttendance)
		assertEquals(9000L, attendance.averageAttendance)
		assertEquals(listOf(8000L, 10000L), attendance.attendanceValues)
		val query = database.statements.single()
		assertEquals(mapOf<Int, Any?>(1 to 10), query.parameters)
		assertTrue(query.sql.contains("summary_json #>> '{details,attendance}'"))
	}

	@Test
	fun save_insertsGameAndPlayerLinesInSingleTransaction() {
		val database = FakeDatabase()
		val summary = sampleSummary()

		GameSummaryRepository(database::connection).save(summary)

		assertFalse(database.autoCommit)
		assertEquals(1, database.commits)
		assertEquals(0, database.rollbacks)
		assertTrue(database.closed)
		assertEquals("commit", database.events[database.events.lastIndex - 1])
		assertEquals("connection.close", database.events.last())
		assertTrue(database.statements.all { it.closed })

		val gameInsert = database.statements.single { it.sql.contains("INSERT INTO games") }
		assertEquals(
				mapOf<Int, Any?>(
						1 to 364L,
						2 to summary.gameDate,
						3 to 3,
						4 to 1,
						5 to summary.rawJson,
						6 to 8,
						7 to 13,
						8 to 10
				),
				gameInsert.parameters
		)
		assertTrue(gameInsert.sql.contains("ON CONFLICT (game_id) DO UPDATE"))
		assertTrue(gameInsert.sql.contains("home.id"))
		assertTrue(gameInsert.sql.contains("visiting.id"))
		assertTrue(gameInsert.sql.contains("seasons.id"))

		val delete = database.statements.single { it.sql.startsWith("DELETE FROM game_player_statistics") }
		assertEquals(mapOf<Int, Any?>(1 to 364L), delete.parameters)

		val playerInserts = database.statements.filter { it.sql.contains("INSERT INTO game_player_statistics") }
		assertEquals(2, playerInserts.size)
		assertEquals(
				mapOf<Int, Any?>(
						1 to 364L, 2 to "20", 3 to false, 4 to 1, 5 to 2, 6 to 3, 7 to 4, 8 to 1,
						9 to 2, 10 to 3, 11 to 1, 12 to 6, 13 to 4, 14 to 0, 15 to 0, 16 to 0,
						17 to 754, 18 to null, 19 to 0, 20 to 0, 21 to 0, 22 to 8
				),
				playerInserts.first().parameters
		)
		assertEquals(
				mapOf<Int, Any?>(
						1 to 364L, 2 to "21", 3 to true, 4 to 0, 5 to 0, 6 to 0, 7 to 0, 8 to 0,
						9 to 0, 10 to 0, 11 to 0, 12 to 0, 13 to 0, 14 to 20, 15 to 20, 16 to 0,
						17 to 3600, 18 to "W", 19 to 0, 20 to 0, 21 to 0, 22 to 8
				),
				playerInserts.last().parameters
		)
		assertTrue(playerInserts.first().sql.contains("teams.id"))
		assertTrue(playerInserts.first().sql.contains("teams.team_number = ?"))

		val playerRegistryInserts = database.statements.filter { it.sql.contains("INSERT INTO players") }
		assertEquals(2, playerRegistryInserts.size)
		assertEquals(
				mapOf<Int, Any?>(1 to "20", 2 to "Skater One", 3 to "C"),
				playerRegistryInserts.first().parameters
		)
		assertTrue(playerRegistryInserts.first().sql.contains("COALESCE(EXCLUDED.position, players.position)"))
	}

	@Test
	fun save_rollsBackAndPropagatesWhenAPlayerLineFails() {
		val failure = IllegalStateException("database write failed")
		val database = FakeDatabase(failOnSql = "INSERT INTO game_player_statistics", failure = failure)

		val thrown = assertFailsWith<IllegalStateException> {
			GameSummaryRepository(database::connection).save(sampleSummary())
		}

		assertSame(failure, thrown)
		assertEquals(0, database.commits)
		assertEquals(1, database.rollbacks)
		assertTrue(database.closed)
	}

	@Test
	fun loadSkatersMapsAggregatedStatisticsAndBindsTeamAndSeason() {
		val database = FakeDatabase(
				queryRows = listOf(
						mapOf(
								"name" to "Skater One",
								"games_played" to 4,
								"goals" to 3,
								"assists" to 5,
								"points" to 8,
								"shots" to 31,
								"plus_minus" to -2,
								"penalty_minutes" to 6
						)
				)
		)

		val skaters = GameSummaryRepository(database::connection).loadSkaters(teamNumber = 8, seasonId = 10)

		assertEquals(1, skaters.size)
		val skater = skaters.single()
		assertEquals("Skater One", skater.name)
		assertEquals("4", skater.gamesPlayed)
		assertEquals("3", skater.goals)
		assertEquals("5", skater.assists)
		assertEquals("8", skater.points)
		assertEquals("31", skater.shots)
		assertEquals("-2", skater.plusMinus)
		assertEquals("6", skater.penaltyMinutes)
		val query = database.statements.single()
		assertEquals(mapOf<Int, Any?>(1 to 8, 2 to 10), query.parameters)
		assertTrue(query.sql.contains("gps.is_goalie = FALSE"))
		assertTrue(query.sql.contains("s.season_id = ?"))
		assertTrue(query.sql.contains("gps.team_id"))
		assertTrue(database.closed)
		assertTrue(query.closed)
	}

	@Test
	fun loadSkaters_returnsEmptyListWhenNoRowsMatch() {
		val database = FakeDatabase()

		assertTrue(GameSummaryRepository(database::connection).loadSkaters(99, 10).isEmpty())
	}

	@Test
	fun loadMilestonesMapsGameRowsAndUsesTheRequestedSeason() {
		val database = FakeDatabase(
				queryRows = listOf(
						mapOf(
								"game_id" to 900L,
								"season_id" to 10,
								"season_type" to "Regular Season",
								"local_game_date" to "2026-11-30",
								"team_number" to 8,
								"player_id" to "20",
								"name" to "Skater One",
								"is_goalie" to false,
								"ice_time_seconds" to 754,
								"goals" to 1,
								"assists" to 0,
								"penalties" to 0,
								"game_winning_goals" to 0,
								"overtime_goals" to 0,
								"goalie_result" to null
						)
				)
		)

		val milestones = GameSummaryRepository(database::connection).loadMilestones(8, 10)

		assertEquals(listOf("1st career PWHL goal", "1st career PWHL game"), milestones.map { it.description })
		assertEquals(900L, milestones.first().gameId)
		assertEquals(java.time.LocalDate.of(2026, 11, 30), milestones.first().gameDate)
		val query = database.statements.single()
		assertEquals(mapOf<Int, Any?>(1 to 8, 2 to 10, 3 to 10), query.parameters)
		assertTrue(query.sql.contains("s.season_id <= ?"))
		assertTrue(query.sql.contains("requested_players"))
		assertTrue(database.closed)
		assertTrue(query.closed)
	}

	@Test
	fun loadGoaliesMapsAggregateStatsAndCalculatesRates() {
		val database = FakeDatabase(
				queryRows = listOf(
						mapOf(
								"name" to "Goalie One",
								"games_played" to 2,
								"ice_time_seconds" to 3661,
								"wins" to 1,
								"losses" to 0,
								"ot_losses" to 1,
								"shootout_losses" to 0,
								"goals_against" to 2,
								"shots" to 30,
								"saves" to 28,
								"goals" to 0,
								"assists" to 1,
								"penalty_minutes" to 2,
								"shutouts" to 1
						)
				)
		)

		val goalies = GameSummaryRepository(database::connection).loadGoalies(teamNumber = 8, seasonId = 10)

		assertEquals(1, goalies.size)
		val goalie = goalies.single()
		assertEquals("Goalie One", goalie.name)
		assertEquals("2", goalie.gamesPlayed)
		assertEquals("61:01", goalie.minutesPlayed)
		assertEquals("1", goalie.wins)
		assertEquals("0", goalie.losses)
		assertEquals("1", goalie.otLosses)
		assertEquals("0", goalie.safeShootoutLosses)
		assertEquals("2", goalie.goalsAgainst)
		assertEquals("1.97", goalie.goalsAgainstAverage)
		assertEquals("30", goalie.shots)
		assertEquals("0.933", goalie.savePercentage)
		assertEquals("1", goalie.shutouts)
		assertEquals("0", goalie.goals)
		assertEquals("1", goalie.assists)
		assertEquals("2", goalie.penaltyMinutes)
		val query = database.statements.single()
		assertEquals(mapOf<Int, Any?>(1 to 8, 2 to 10), query.parameters)
		assertTrue(query.sql.contains("gps.is_goalie = TRUE"))
		assertTrue(query.sql.contains("s.season_id = ?"))
		assertTrue(query.sql.contains("gps.team_id"))
		assertTrue(query.sql.contains("gps.ice_time_seconds > 0"))
		assertTrue(database.closed)
		assertTrue(query.closed)
	}

	@Test
	fun loadGoaliesFormatsZeroRatesWithoutDivisionByZero() {
		val database = FakeDatabase(
				queryRows = listOf(
						mapOf(
								"name" to "Goalie Two",
								"games_played" to 0,
								"ice_time_seconds" to 0,
								"wins" to 0,
								"losses" to 0,
								"ot_losses" to 0,
								"shootout_losses" to 0,
								"goals_against" to 0,
								"shots" to 0,
								"saves" to 0,
								"goals" to 0,
								"assists" to 0,
								"penalty_minutes" to 0,
								"shutouts" to 0
						)
				)
		)

		val goalie = GameSummaryRepository(database::connection).loadGoalies(8, 10).single()

		assertEquals("0:00", goalie.minutesPlayed)
		assertEquals("0.00", goalie.goalsAgainstAverage)
		assertEquals("0.000", goalie.savePercentage)
	}

	private fun sampleSummary() = GameSummary(
			gameId = 364,
			seasonId = 10,
			gameDate = "2026-11-30T16:00:00-05:00",
			homeTeamNumber = 8,
			visitingTeamNumber = 13,
			homeGoals = 3,
			visitingGoals = 1,
			rawJson = """{"details":{"id":364}}""",
			players = listOf(
					GamePlayerSummary(
							playerId = "20",
							name = "Skater One",
							position = "C",
							teamNumber = 8,
							isGoalie = false,
							goals = 1,
							assists = 2,
							points = 3,
							shots = 4,
							plusMinus = 1,
							penaltyMinutes = 2,
							hits = 3,
							blockedShots = 1,
							faceoffAttempts = 6,
							faceoffWins = 4,
							saves = 0,
							shotsAgainst = 0,
							goalsAgainst = 0,
							iceTimeSeconds = 754,
							goalieResult = null
					),
					GamePlayerSummary(
							playerId = "21",
							name = "Goalie One",
							position = "G",
							teamNumber = 8,
							isGoalie = true,
							goals = 0,
							assists = 0,
							points = 0,
							shots = 0,
							plusMinus = 0,
							penaltyMinutes = 0,
							hits = 0,
							blockedShots = 0,
							faceoffAttempts = 0,
							faceoffWins = 0,
							saves = 20,
							shotsAgainst = 20,
							goalsAgainst = 0,
							iceTimeSeconds = 3600,
							goalieResult = "W"
					)
			)
	)

	private inner class FakeDatabase(
			private val queryRows: List<Map<String, Any?>> = emptyList(),
			private val failOnSql: String? = null,
			private val failure: RuntimeException = IllegalStateException("Configured database failure"),
	) {
		val statements = mutableListOf<RecordedStatement>()
		val events = mutableListOf<String>()
		var autoCommit: Boolean = true
			private set
		var commits = 0
			private set
		var rollbacks = 0
			private set
		var closed = false
			private set

		fun connection(): Connection = makeProxy(Connection::class.java) { method, args ->
			when (method.name) {
				"setAutoCommit" -> {
					autoCommit = args[0] as Boolean
					events += "autoCommit:$autoCommit"
					null
				}

				"getAutoCommit" -> autoCommit
				"prepareStatement" -> {
					val sql = args[0] as String
					RecordedStatement(sql).also {
						statements += it
						events += "prepare"
					}.proxy(queryRows, failOnSql, failure)
				}

				"commit" -> {
					commits++
					events += "commit"
					null
				}

				"rollback" -> {
					rollbacks++
					events += "rollback"
					null
				}

				"close" -> {
					closed = true
					events += "connection.close"
					null
				}

				"isClosed" -> closed
				else -> defaultValue(method.returnType)
			}
		}
	}

	private inner class RecordedStatement(val sql: String) {
		val parameters = mutableMapOf<Int, Any?>()
		var closed = false

		fun proxy(
				queryRows: List<Map<String, Any?>>,
				failOnSql: String?,
				failure: RuntimeException,
		): PreparedStatement = makeProxy(PreparedStatement::class.java) { method, args ->
			when {
				method.name.startsWith("set") && args.size >= 2 && args[0] is Int -> {
					parameters[args[0] as Int] = args[1]
					null
				}

				method.name == "executeUpdate" -> {
					if (failOnSql != null && sql.contains(failOnSql)) throw failure
					1
				}

				method.name == "executeQuery" -> resultSet(queryRows)
				method.name == "close" -> {
					closed = true
					null
				}

				method.name == "isClosed" -> closed
				else -> defaultValue(method.returnType)
			}
		}
	}

	private fun resultSet(rows: List<Map<String, Any?>>): ResultSet {
		var rowIndex = -1
		var closed = false
		return makeProxy(ResultSet::class.java) { method, args ->
			when (method.name) {
				"next" -> ++rowIndex < rows.size
				"getString" -> rows[rowIndex][args[0] as String]?.toString()
				"getInt" -> (rows[rowIndex][args[0] as String] as? Number)?.toInt() ?: 0
				"getLong" -> (rows[rowIndex][args[0] as String] as? Number)?.toLong() ?: 0L
				"getDate" -> rows[rowIndex][args[0] as String] as? java.sql.Date
				"getBoolean" -> rows[rowIndex][args[0] as String] as? Boolean ?: false
				"close" -> {
					closed = true
					null
				}

				"isClosed" -> closed
				else -> defaultValue(method.returnType)
			}
		}
	}

	private fun <T> makeProxy(type: Class<T>, handler: (java.lang.reflect.Method, Array<out Any?>) -> Any?): T {
		val invocationHandler = InvocationHandler { proxy, method, args ->
			when (method.name) {
				"toString" -> "Fake${type.simpleName}"
				"hashCode" -> System.identityHashCode(proxy)
				"equals" -> proxy === args?.firstOrNull()
				else -> handler(method, args ?: emptyArray())
			}
		}
		return assertNotNull(
				type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type), invocationHandler))
		)
	}

	private fun defaultValue(type: Class<*>): Any? = when (type) {
		java.lang.Boolean.TYPE -> false
		java.lang.Byte.TYPE -> 0.toByte()
		java.lang.Short.TYPE -> 0.toShort()
		java.lang.Integer.TYPE -> 0
		java.lang.Long.TYPE -> 0L
		java.lang.Float.TYPE -> 0f
		java.lang.Double.TYPE -> 0.0
		java.lang.Character.TYPE -> '\u0000'
		else -> null
	}
}
