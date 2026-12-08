package us.mavelo.formatting

import us.mavelo.pwhl.GoaltendingLeader
import us.mavelo.pwhl.ScoringLeader
import us.mavelo.pwhl.Season
import us.mavelo.pwhl.Team
import us.mavelo.pwhl.TeamAttendance
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class LeagueStatisticsFormatter(
		private val season: Season,
		private val updatedDate: LocalDate = LocalDate.now(),
) {
	fun format(
			scoringLeaders: List<ScoringLeader>,
			goaltendingLeaders: List<GoaltendingLeader>,
			attendance: List<TeamAttendance>,
	): String = buildString {
		appendLine("===Statistics===")
		appendLine()
		appendLine("====Scoring leaders====")
		appendUpdatedNote()
		appendLine()
		appendLine("{| class=\"wikitable sortable\"")
		appendLine("|+ ${season.title}")
		appendLine("|-")
		appendLine("! scope=\"col\" | Player")
		appendLine("! scope=\"col\" | Team")
		appendLine("! scope=\"col\" | {{abbr|GP|Games played}}")
		appendLine("! scope=\"col\" | {{abbr|G|Goals}}")
		appendLine("! scope=\"col\" | {{abbr|A|Assists}}")
		appendLine("! scope=\"col\" | {{abbr|Pts|Points}}")
		appendLine("! scope=\"col\" | {{abbr|+/−|Plus/minus}}")
		appendLine("! scope=\"col\" | {{abbr|PIM|Penalty minutes}}")
		scoringLeaders.forEach { leader ->
			appendLine("|-")
			appendLine("! scope=\"row\" | [[${getWikiName(leader.name)}]]")
			appendLine("| ${formatTeamLinks(leader.teams)} || ${leader.gamesPlayed} || ${leader.goals} || ${leader.assists} || ${leader.points} || ${formatPlusMinus(leader.plusMinus)} || ${leader.penaltyMinutes}")
		}
		appendLine("|}")
		appendLine()
		appendLine("====Goaltending leaders====")
		appendUpdatedNote()
		appendLine()
		appendLine("{| class=\"wikitable sortable\"")
		appendLine("|+ ${season.title}")
		appendLine("|-")
		appendLine("! scope=\"col\" | Player")
		appendLine("! scope=\"col\" | Team")
		appendLine("! scope=\"col\" | {{abbr|GP|Games played}}")
		appendLine("! scope=\"col\" | {{abbr|TOI|Time on ice}}")
		appendLine("! scope=\"col\" | {{abbr|W|Wins}}")
		appendLine("! scope=\"col\" | {{abbr|L|Losses}}")
		appendLine("! scope=\"col\" | {{abbr|OTL|Overtime losses}}")
		appendLine("! scope=\"col\" | {{abbr|GA|Goals against}}")
		appendLine("! scope=\"col\" | {{abbr|SO|Shutouts}}")
		appendLine("! scope=\"col\" | {{abbr|SV%|Save percentage}}")
		appendLine("! scope=\"col\" | {{abbr|GAA|Goals against average}}")
		goaltendingLeaders.forEach { leader ->
			appendLine("|-")
			appendLine("! scope=\"row\" | [[${getWikiName(leader.name)}]]")
			appendLine("| ${formatTeamLinks(leader.teams)} || ${leader.gamesPlayed} || ${leader.timeOnIce} || ${leader.wins} || ${leader.losses} || ${leader.overtimeLosses} || ${leader.goalsAgainst} || ${leader.shutouts} || ${leader.savePercentage} || ${leader.goalsAgainstAverage}")
		}
		appendLine("|}")
		appendLine()
		appendLine("====Attendance====")
		appendUpdatedNote()
		appendLine()
		appendLine("{| class=\"wikitable sortable\" style=\"text-align: center;\"")
		appendLine("|-")
		appendLine("! scope=\"col\" | Home team")
		appendLine("! scope=\"col\" | Home games")
		appendLine("! scope=\"col\" | Average attendance")
		appendLine("! scope=\"col\" | Total attendance")
		attendance.sortedByDescending { it.averageAttendance }.forEach { row ->
			appendLine("|-")
			appendLine("! scope=\"row\" | ${formatTeamLinks(row.team)}")
			val values = row.attendanceValues.joinToString("|")
			appendLine("| ${row.gamesPlayed}")
			appendLine("! {{#invoke:Math|precision_format|{{average|$values|round=0}}|0}}")
			appendLine("| {{#invoke:Math|precision_format|{{sum|$values|round=0}}|0}}")
		}
		if (attendance.isNotEmpty()) {
			val leagueValues = attendance.flatMap { it.attendanceValues }.joinToString("|")
			val leagueGames = attendance.sumOf { it.gamesPlayed }
			appendLine("|- class=\"sortbottom\" style=\"background-color: #e0e0e0;\"")
			appendLine("| '''League'''")
			appendLine("| '''$leagueGames'''")
			appendLine("| '''{{#invoke:Math|precision_format|{{average|$leagueValues|round=0}}|0}}'''")
			appendLine("| '''{{#invoke:Math|precision_format|{{sum|$leagueValues|round=0}}|0}}'''")
		}
		append("|}")
	}

	private fun getWikiName(name: String): String? = PlayerNameProcessor().processWikiName(name)

	private fun StringBuilder.appendUpdatedNote() {
		val formattedDate = updatedDate.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US))
		appendLine("{{Updated|$formattedDate}}")
	}

	private fun formatTeamLinks(shortNames: String): String =
			shortNames.split('/').joinToString("<br>") { shortName ->
				val team = Team.entries.firstOrNull { it.shortName == shortName }
						?: error("Unknown team short name in statistics: $shortName")
				"[[${season.title.substringBefore(' ')} ${team.wikiName} season|${team.wikiLabel}]]"
			}

	private fun formatPlusMinus(value: Int): String = when {
		value > 0 -> "{{sort|$value|+$value}}"
		value < 0 -> "{{sort|$value|${value.toString().replace("-", "–")}}}"
		else -> "{{sort|0|0}}"
	}
}
