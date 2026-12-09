package us.mavelo.pwhl

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerMilestoneCalculatorTest {
	@Test
	fun calculate_detectsSkaterCareerThresholdsAcrossTeamsAndSeasons() {
		val history = (1..4).map { gameId ->
			stats(
					gameId = gameId.toLong(),
					seasonId = 7,
					teamNumber = 1,
					playerId = "skater",
					iceTimeSeconds = 600,
					goals = 1,
					assists = 1,
					penalties = 1
			)
		}
		val milestoneGame = stats(
				gameId = 5,
				seasonId = 8,
				teamNumber = 2,
				playerId = "skater",
				iceTimeSeconds = 600,
				goals = 1,
				assists = 1,
				penalties = 1,
				gameWinningGoals = 1,
				overtimeGoals = 1
		)
		val zeroIceTimeGame = stats(
				gameId = 6,
				seasonId = 8,
				teamNumber = 2,
				playerId = "skater",
				iceTimeSeconds = 0
		)

		val milestones = PlayerMilestoneCalculator().calculate(
				history + zeroIceTimeGame + milestoneGame,
				teamNumber = 2,
				seasonId = 8
		)

		assertEquals(
				listOf(
						"5th career PWHL goal",
						"5th career PWHL assist",
						"1st career PWHL game-winning goal",
						"1st career PWHL overtime goal",
						"5th career PWHL penalty",
						"5th career PWHL game"
				),
				milestones.map { it.description }
		)
		assertEquals(listOf(5L), milestones.map { it.gameId }.distinct())
	}

	@Test
	fun calculate_tracksHatTrickOncePerGame() {
		val hatTrick = stats(
				gameId = 1,
				seasonId = 8,
				teamNumber = 2,
				playerId = "skater",
				goals = 3
		)

		val milestones = PlayerMilestoneCalculator().calculate(listOf(hatTrick), 2, 8)

		assertEquals(listOf("1st career PWHL goal", "1st career PWHL hat-trick"), milestones.map { it.description })
		assertEquals(listOf(1L), milestones.map { it.gameId }.distinct())
	}

	@Test
	fun calculate_tracksGoalieShutouts() {
		val shutout = stats(
				gameId = 1,
				seasonId = 8,
				teamNumber = 2,
				playerId = "goalie",
				isGoalie = true,
				iceTimeSeconds = 600,
				goalieResult = "W",
				goalsAgainst = 0
		)
		val goalsAllowed = stats(
				gameId = 2,
				seasonId = 8,
				teamNumber = 2,
				playerId = "goalie",
				isGoalie = true,
				iceTimeSeconds = 600,
				goalieResult = "L",
				goalsAgainst = 1
		)

		val milestones = PlayerMilestoneCalculator().calculate(listOf(goalsAllowed, shutout), 2, 8)

		assertEquals(
			listOf(
					"1st career PWHL win",
					"1st career PWHL shutout",
					"1st career PWHL game",
					"1st career PWHL loss"
			),
				milestones.map { it.description }
		)
	}

	@Test
	fun calculate_ordersGoalieMilestonesByGoalsAssistsResultsPenaltiesThenGames() {
		val goalie = stats(
				gameId = 1,
				seasonId = 8,
				teamNumber = 2,
				playerId = "goalie",
				isGoalie = true,
				iceTimeSeconds = 600,
				goals = 1,
				assists = 1,
				penalties = 1,
				goalieResult = "W"
		)

		val milestones = PlayerMilestoneCalculator().calculate(listOf(goalie), 2, 8)

		assertEquals(
				listOf(
						"1st career PWHL goal",
						"1st career PWHL assist",
						"1st career PWHL win",
						"1st career PWHL penalty",
						"1st career PWHL game"
				),
				milestones.map { it.description }
		)
	}

	@Test
	fun calculate_tracksGoalieResultsAndPlayoffCareerTotals() {
		val goalieHistory = (1..4).map { gameId ->
			stats(
					gameId = gameId.toLong(),
					seasonId = 7,
					teamNumber = 1,
					playerId = "goalie",
					isGoalie = true,
					iceTimeSeconds = 600,
					goalieResult = "W"
			)
		}
		val playoffGoal = stats(
				gameId = 5,
				seasonId = 9,
				seasonType = "Playoffs",
				teamNumber = 2,
				playerId = "skater",
				iceTimeSeconds = 600,
				goals = 1
		)
		val skaterHistory = (1..4).map { gameId ->
			stats(
					gameId = gameId.toLong(),
					seasonId = 7,
					teamNumber = 1,
					playerId = "skater",
					iceTimeSeconds = 600,
					goals = 1
			)
		}
		val goalieWin = stats(
				gameId = 5,
				seasonId = 9,
				seasonType = "Playoffs",
				teamNumber = 2,
				playerId = "goalie",
				isGoalie = true,
				iceTimeSeconds = 600,
				goalieResult = "W",
				goals = 1,
				assists = 1,
				penalties = 1
		)
		val goalieLosses = listOf("L", "OTL", "SOL").mapIndexed { index, result ->
			stats(
					gameId = (index + 6).toLong(),
					seasonId = 9,
					seasonType = "Playoffs",
					teamNumber = 2,
					playerId = "goalie",
					isGoalie = true,
					iceTimeSeconds = 600,
					goalieResult = result
			)
		}

		val milestones = PlayerMilestoneCalculator().calculate(
				goalieHistory + skaterHistory + playoffGoal + goalieWin + goalieLosses,
				teamNumber = 2,
				seasonId = 9
		)

		assertEquals(
				setOf(
						"5th career PWHL game",
						"5th career PWHL win",
						"1st career PWHL goal",
						"1st career PWHL assist",
						"5th career PWHL goal",
						"1st career PWHL playoff game",
						"1st career PWHL playoff goal",
						"1st career PWHL playoff assist",
						"1st career PWHL playoff win",
						"1st career PWHL penalty",
						"1st career PWHL playoff penalty",
						"1st career PWHL loss",
						"1st career PWHL overtime loss",
						"1st career PWHL shootout loss",
						"1st career PWHL playoff loss",
						"1st career PWHL playoff overtime loss",
						"1st career PWHL playoff shootout loss"
				),
				milestones.map { it.description }.toSet()
		)
	}

	private fun stats(
			gameId: Long,
			seasonId: Int,
			seasonType: String = "Regular Season",
			teamNumber: Int,
			playerId: String,
			isGoalie: Boolean = false,
			iceTimeSeconds: Int = 0,
			goals: Int = 0,
			assists: Int = 0,
			penalties: Int = 0,
			gameWinningGoals: Int = 0,
			overtimeGoals: Int = 0,
			goalieResult: String? = null,
			goalsAgainst: Int = 1,
	) = GamePlayerMilestoneStats(
			gameId = gameId,
			seasonId = seasonId,
			seasonType = seasonType,
			gameDate = LocalDate.of(2026, 1, gameId.toInt()),
			teamNumber = teamNumber,
			playerId = playerId,
			playerName = playerId,
			isGoalie = isGoalie,
			iceTimeSeconds = iceTimeSeconds,
			goals = goals,
			assists = assists,
			penalties = penalties,
			gameWinningGoals = gameWinningGoals,
			overtimeGoals = overtimeGoals,
			goalieResult = goalieResult,
			goalsAgainst = goalsAgainst
	)
}
