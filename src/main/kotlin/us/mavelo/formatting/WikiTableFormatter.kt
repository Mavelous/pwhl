package us.mavelo.formatting

import us.mavelo.pwhl.Season
import us.mavelo.pwhl.Team
import us.mavelo.pwhl.json.goalie.GoalieRow
import us.mavelo.pwhl.json.skater.PrintableSkaterStats

class WikiTableFormatter(private val team: Team, private val season: Season) {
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
        appendLine(" || ${skater.penaltyMinutes}")
    }

    fun formatGoalieRow(goalie: GoalieRow): String = buildString {
        appendLine("|-")
        appendLine("! scope=\"row\" style=\"text-align:left;\" | [[${getWikiName(goalie.name)}]]")
        appendLine("| ${goalie.gamesPlayed} || ${goalie.minutesPlayed} || ${goalie.wins} || ${goalie.losses} || ${goalie.otLosses} || ${goalie.safeShootoutLosses} || ${goalie.goalsAgainst} || ${goalie.goalsAgainstAverage} || ${goalie.shots} || ${goalie.savePercentage} || ${goalie.shutouts} || ${goalie.goals} || ${goalie.assists} || ${goalie.penaltyMinutes}")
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
