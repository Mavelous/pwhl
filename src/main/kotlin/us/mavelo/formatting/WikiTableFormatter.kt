package us.mavelo.formatting

import us.mavelo.pwhl.PlayerMilestone
import us.mavelo.pwhl.Season
import us.mavelo.pwhl.Team
import us.mavelo.pwhl.json.goalie.GoalieRow
import us.mavelo.pwhl.json.skater.PrintableSkaterStats
import java.time.format.DateTimeFormatter
import java.util.Locale

class WikiTableFormatter(private val team: Team, private val season: Season) {
	fun formatMilestones(milestones: List<PlayerMilestone>): String = buildString {
		appendLine("===Milestones===")
		appendLine()
		appendLine("{| class=\"wikitable\"")
		appendLine("|+ style=\"background:#FFFFFF; border-top:${team.topColor} 5px solid; border-bottom:${team.bottomColor} 5px solid;\"|${season.type}")
		appendLine("|-")
		appendLine("! scope=\"col\" | Date")
		appendLine("! scope=\"col\" | Player")
		appendLine("! scope=\"col\" | Milestone")

		val linkedPlayerIds = mutableSetOf<String>()
		milestones.groupBy { it.gameId }.values.forEach { gameMilestones ->
			val date = gameMilestones.first().gameDate.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US))
			val firstGameMilestones = gameMilestones.filter { it.description == "1st career PWHL game" }
			val otherMilestones = gameMilestones.filterNot { it.description == "1st career PWHL game" }
			val playerMilestones = otherMilestones.groupBy { it.playerId }.values
					.map { it.sortedWith(milestoneComparator()) }
					.sortedWith(playerMilestoneGroupComparator())
			var firstRow = true
			playerMilestones.forEach { milestonesForPlayer ->
					val playerName = formatPlayerName(milestonesForPlayer.first(), linkedPlayerIds)
				milestonesForPlayer.forEachIndexed { index, milestone ->
					appendLine("|-")
					if (firstRow) {
						appendLine("! scope=\"rowgroup\" rowspan=\"${gameMilestones.size}\" | $date<ref group=\"Box\" name=\"game-${gameMilestones.first().gameId}\" />")
						firstRow = false
					}
					if (index == 0) {
						if (milestonesForPlayer.size > 1) {
							appendLine("| rowspan=\"${milestonesForPlayer.size}\" | $playerName || ${milestone.description}")
						} else {
							appendLine("| $playerName || ${milestone.description}")
						}
					} else {
						appendLine("| ${milestone.description}")
					}
				}
			}
			if (firstGameMilestones.isNotEmpty()) {
				firstGameMilestones.sortedWith(playerNameComparator()).forEachIndexed { index, milestone ->
					appendLine("|-")
					if (firstRow) {
						appendLine("! scope=\"rowgroup\" rowspan=\"${gameMilestones.size}\" | $date<ref group=\"Box\" name=\"game-${milestone.gameId}\" />")
						firstRow = false
					}
					if (index == 0) {
						if (firstGameMilestones.size > 1) {
							appendLine("| ${formatPlayerName(milestone, linkedPlayerIds)} || rowspan=\"${firstGameMilestones.size}\" | ${milestone.description}")
						} else {
							appendLine("| ${formatPlayerName(milestone, linkedPlayerIds)} || ${milestone.description}")
						}
					} else {
						appendLine("| ${formatPlayerName(milestone, linkedPlayerIds)}")
					}
				}
			}
		}
		append("|}")
	}

	private fun formatPlayerName(milestone: PlayerMilestone, linkedPlayerIds: MutableSet<String>): String? {
		val playerName = getWikiName(milestone.playerName)
		return if (linkedPlayerIds.add(milestone.playerId)) "[[$playerName]]" else playerName
	}

	private fun String.lastNameSortKey(): String = substringAfterLast(' ').lowercase(Locale.ROOT)

	private fun playerNameComparator(): Comparator<PlayerMilestone> =
			compareBy<PlayerMilestone> { it.playerName.lastNameSortKey() }
					.thenBy { it.playerName.lowercase(Locale.ROOT) }
					.thenBy { it.playerId }

	private fun milestoneComparator(): Comparator<PlayerMilestone> =
			compareBy<PlayerMilestone> { it.description.statRank() }
					.thenByDescending { it.description.milestoneNumber() }
					.thenBy { it.description }

	private fun playerMilestoneGroupComparator(): Comparator<List<PlayerMilestone>> =
			compareBy<List<PlayerMilestone>> { it.first().description.statRank() }
					.thenByDescending { it.first().description.milestoneNumber() }
					.thenComparator { left, right -> playerNameComparator().compare(left.first(), right.first()) }

	private fun String.milestoneNumber(): Int =
			Regex("""^(\d+)(?:st|nd|rd|th)\b""").find(this)?.groupValues?.get(1)?.toIntOrNull() ?: 0

	private fun String.statRank(): Int {
		val stat = substringAfter(" PWHL").removePrefix(" playoff ").trim()
		return when (stat) {
			"goal" -> 0
			"hat-trick" -> 1
			"game-winning goal" -> 2
			"assist" -> 3
			"overtime goal" -> 4
			"win" -> 5
			"shutout" -> 6
			"loss" -> 7
			"overtime loss" -> 8
			"shootout loss" -> 9
			"penalty" -> 10
			"game" -> 11
			else -> Int.MAX_VALUE
		}
	}

	fun formatSkaterTableHeader(): String = """
        {| class="wikitable sortable" style="text-align:center;"
        |+ style="background:#fff; border-top:${team.topColor} 5px solid; border-bottom:${team.bottomColor} 5px solid;"|${season.type}<ref name="${team.toString().lowercase()}-stats" />
        |-
        ! scope="col" | Player
        ! scope="col" | {{abbr|GP|Games played}}
        ! scope="col" | {{abbr|G|Goals}}
        ! scope="col" | {{abbr|A|Assists}}
        ! scope="col" | {{abbr|Pts|Points}}
        ! scope="col" | {{abbr|SOG|Shots on Goal}}
        ! scope="col" data-sort-type="number" | {{abbr|+/−|Plus/Minus}}
        ! scope="col" | {{abbr|PIM|Penalty minutes}}
    """.trimIndent()

	fun formatGoalieTableHeader(): String = """
        {| class="wikitable sortable" style="text-align:center"
        |-
        |+ colspan="16" style="background:#fff; border-top:${team.topColor} 5px solid; border-bottom:${team.bottomColor} 5px solid;"|${season.type}<ref name="${team.toString().lowercase()}-goalie-stats" />
        |-
        ! scope="col" | Player
        ! scope="col" | {{abbr|GP|Games played}}
        ! scope="col" | {{abbr|TOI|Time on ice}}
        ! scope="col" | {{abbr|W|Win}}
        ! scope="col" | {{abbr|L|Loss}}
        ! scope="col" | {{abbr|OT|Overtime losses}}
        ! scope="col" | {{abbr|SOL|Shootout losses}}
        ! scope="col" | {{abbr|GA|Goals against}}
        ! scope="col" | {{abbr|GAA|Goals against average}}
        ! scope="col" | {{abbr|SA|Shots against}}
        ! scope="col" | {{abbr|SV%|Save percentage}}
        ! scope="col" | {{abbr|SO|Shutouts}}
        ! scope="col" | {{abbr|G|Goals}}
        ! scope="col" | {{abbr|A|Assists}}
        ! scope="col" | {{abbr|PIM|Penalty minutes}}
    """.trimIndent()

	fun formatSkaterRow(skater: PrintableSkaterStats): String = buildString {
		appendLine("|-")
		appendLine("! scope=\"row\" style=\"text-align:left;\" | [[${getWikiName(skater.name)}]]")
		append("| ${skater.gamesPlayed} || ${skater.goals} || ${skater.assists} || ${skater.points} || ${skater.shots} || ")
		append(formatPlusMinus(skater.plusMinus))
		append(" || ${skater.penaltyMinutes}")
	}

	fun formatGoalieRow(goalie: GoalieRow): String = buildString {
		appendLine("|-")
		appendLine("! scope=\"row\" style=\"text-align:left;\" | [[${getWikiName(goalie.name)}]]")
		append("| ${goalie.gamesPlayed} || ${goalie.minutesPlayed} || ${goalie.wins} || ${goalie.losses} || ${goalie.otLosses} || ${goalie.safeShootoutLosses} || ${goalie.goalsAgainst} || ${goalie.goalsAgainstAverage} || ${goalie.shots} || ${goalie.savePercentage} || ${goalie.shutouts} || ${goalie.goals} || ${goalie.assists} || ${goalie.penaltyMinutes}")
	}

	private fun formatPlusMinus(plusMinus: String?): String {
		val numericValue = plusMinus?.toIntOrNull() ?: 0

		return when {
			numericValue > 0 -> "{{sort|$plusMinus|+$plusMinus}}"
			numericValue < 0 -> "{{sort|$plusMinus|${plusMinus?.replace("-", "–")}}}"
			else -> "{{sort|$plusMinus|$plusMinus}}"
		}
	}

	private fun getWikiName(name: String?): String? = PlayerNameProcessor().processWikiName(name)
}
