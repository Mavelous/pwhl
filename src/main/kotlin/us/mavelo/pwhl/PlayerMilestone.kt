package us.mavelo.pwhl

import java.time.LocalDate

data class PlayerMilestone(
		val gameId: Long,
		val gameDate: LocalDate,
		val playerId: String,
		val playerName: String,
		val description: String,
)

data class GamePlayerMilestoneStats(
		val gameId: Long,
		val seasonId: Int,
		val seasonType: String,
		val gameDate: LocalDate,
		val teamNumber: Int,
		val playerId: String,
		val playerName: String,
		val isGoalie: Boolean,
		val iceTimeSeconds: Int,
		val goals: Int,
		val assists: Int,
		val penalties: Int,
		val gameWinningGoals: Int,
		val overtimeGoals: Int,
		val goalieResult: String?,
		val goalsAgainst: Int,
)

class PlayerMilestoneCalculator {
	private data class Stat(val label: String, val value: Int)

	fun calculate(
			gameStats: List<GamePlayerMilestoneStats>,
			teamNumber: Int,
			seasonId: Int,
	): List<PlayerMilestone> {
		val careerTotals = mutableMapOf<String, MutableMap<String, Int>>()
		val milestones = mutableListOf<PlayerMilestone>()

		gameStats.sortedWith(compareBy<GamePlayerMilestoneStats> { it.gameDate }.thenBy { it.gameId })
				.forEach { game ->
					if (game.seasonId > seasonId) return@forEach
					if (game.seasonType.equals("Preseason", ignoreCase = true)) return@forEach
					val totals = careerTotals.getOrPut(game.playerId) { mutableMapOf() }
					val emitMilestones = game.teamNumber == teamNumber && game.seasonId == seasonId
					val stats = statsFor(game)
					stats.forEach { stat ->
						recordMilestones(game, totals, stat, milestones, isPlayoff = false, emit = emitMilestones)
						if (game.seasonType.equals("Playoffs", ignoreCase = true)) {
							recordMilestones(game, totals, stat, milestones, isPlayoff = true, emit = emitMilestones)
						}
					}
				}
		return milestones
	}

	private fun statsFor(game: GamePlayerMilestoneStats): List<Stat> = buildList {
		if (game.goals > 0) {
			add(Stat("goal", game.goals))
			if (game.goals >= 3) add(Stat("hat-trick", 1))
		}
		if (game.assists > 0) add(Stat("assist", game.assists))
		if (game.isGoalie) {
			when (game.goalieResult) {
				"W" -> add(Stat("win", 1))
				"L" -> add(Stat("loss", 1))
				"OTL" -> add(Stat("overtime loss", 1))
				"SOL" -> add(Stat("shootout loss", 1))
			}
			if (game.iceTimeSeconds > 0 && game.goalsAgainst == 0) {
				add(Stat("shutout", 1))
			}
			if (game.penalties > 0) add(Stat("penalty", game.penalties))
			if (game.iceTimeSeconds > 0) add(Stat("game", 1))
		} else {
			if (game.gameWinningGoals > 0) add(Stat("game-winning goal", game.gameWinningGoals))
			if (game.overtimeGoals > 0) add(Stat("overtime goal", game.overtimeGoals))
			if (game.penalties > 0) add(Stat("penalty", game.penalties))
			if (game.iceTimeSeconds > 0) add(Stat("game", 1))
		}
	}

	private fun recordMilestones(
			game: GamePlayerMilestoneStats,
			totals: MutableMap<String, Int>,
			stat: Stat,
			milestones: MutableList<PlayerMilestone>,
			isPlayoff: Boolean,
			emit: Boolean,
	) {
		val key = if (isPlayoff) "playoff:${stat.label}" else stat.label
		val previous = totals[key] ?: 0
		val current = previous + stat.value
		totals[key] = current
		MILESTONES.filter { it in (previous + 1)..current }.forEach { threshold ->
			val playoff = if (isPlayoff) " playoff" else ""
			if (emit) {
				milestones += PlayerMilestone(
						gameId = game.gameId,
						gameDate = game.gameDate,
						playerId = game.playerId,
						playerName = game.playerName,
						description = "${threshold.ordinal()} career PWHL$playoff ${stat.label}"
				)
			}
		}
	}

	private fun Int.ordinal(): String {
		val suffix = when {
			this % 100 in 11..13 -> "th"
			this % 10 == 1 -> "st"
			this % 10 == 2 -> "nd"
			this % 10 == 3 -> "rd"
			else -> "th"
		}
		return "$this$suffix"
	}

	private companion object {
		val MILESTONES = listOf(1, 5, 10, 15, 20, 30, 40, 50, 75, 100)
	}
}
