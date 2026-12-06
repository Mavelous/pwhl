package us.mavelo.formatting

import us.mavelo.pwhl.Season
import us.mavelo.pwhl.Team
import us.mavelo.pwhl.PlayerMilestone
import us.mavelo.pwhl.json.goalie.GoalieRow
import us.mavelo.pwhl.json.skater.PrintableSkaterStats
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WikiTableFormatterTest {
	private val formatter = WikiTableFormatter(Team.BOSTON, Season.SEASON_2025_26_REGULAR_SEASON)

	@Test
	fun formatMilestones_ranksStatsBeforeSortingPlayersAlphabetically() {
		val table = formatter.formatMilestones(
				listOf(
						PlayerMilestone(210, LocalDate.of(2025, 11, 21), "1", "Clair DeGeorge", "1st career PWHL game"),
						PlayerMilestone(210, LocalDate.of(2025, 11, 21), "1", "Clair DeGeorge", "1st career PWHL penalty"),
						PlayerMilestone(210, LocalDate.of(2025, 11, 21), "2", "Kendall Cooper", "1st career PWHL game"),
						PlayerMilestone(210, LocalDate.of(2025, 11, 21), "2", "Kendall Cooper", "1st career PWHL penalty"),
						PlayerMilestone(210, LocalDate.of(2025, 11, 21), "3", "Katie Chan", "1st career PWHL game-winning goal"),
						PlayerMilestone(210, LocalDate.of(2025, 11, 21), "4", "Jules Constantinople", "1st career PWHL goal"),
						PlayerMilestone(210, LocalDate.of(2025, 11, 21), "4", "Jules Constantinople", "5th career PWHL assist"),
						PlayerMilestone(210, LocalDate.of(2025, 11, 21), "4", "Jules Constantinople", "1st career PWHL penalty"),
						PlayerMilestone(210, LocalDate.of(2025, 11, 21), "5", "Manon McMahon", "10th career PWHL goal"),
						PlayerMilestone(210, LocalDate.of(2025, 11, 21), "6", "Ashton Bell", "15th career PWHL assist"),
						PlayerMilestone(216, LocalDate.of(2025, 11, 28), "2", "Chloe Aurard", "5th career PWHL assist")
				)
		)

		assertTrue(table.contains("===Milestones==="))
		assertTrue(table.contains("! scope=\"rowgroup\" rowspan=\"10\" | November 21, 2025<ref group=\"Box\" name=\"game-210\" />"))
		assertTrue(table.contains("| [[Chloé Aurard]] || 5th career PWHL assist"))
		val manonGoalPosition = table.indexOf("10th career PWHL goal")
		val julesGoalPosition = table.indexOf("1st career PWHL goal")
		val julesNamePosition = table.indexOf("| rowspan=\"3\" | [[Jules Constantinople]]")
		val winningGoalPosition = table.indexOf("1st career PWHL game-winning goal")
		val ashtonAssistPosition = table.indexOf("15th career PWHL assist")
		val lastPenaltyPosition = table.lastIndexOf("1st career PWHL penalty")
		val firstGamePosition = table.indexOf("rowspan=\"2\" | 1st career PWHL game")
		assertTrue(manonGoalPosition in 0 until julesNamePosition)
		assertTrue(julesNamePosition in 0 until julesGoalPosition)
		assertTrue(julesGoalPosition in 0 until winningGoalPosition)
		assertTrue(winningGoalPosition in 0 until ashtonAssistPosition)
		assertTrue(ashtonAssistPosition in 0 until lastPenaltyPosition)
		assertTrue(lastPenaltyPosition in 0 until firstGamePosition)
		assertTrue(table.contains("| [[Kendall Cooper]] || rowspan=\"2\" | 1st career PWHL game"))
		assertTrue(table.contains("| [[Clair DeGeorge]]"))
	}

	@Test
	fun formatSkaterTableHeader_includesWikiTableMetadata() {
		val header = formatter.formatSkaterTableHeader()

		assertTrue(header.contains("{| class=\"wikitable sortable\" style=\"text-align:center;\""))
		assertTrue(header.contains("border-top:#173F35 5px solid"))
		assertTrue(header.contains("Regular Season"))
		assertTrue(header.contains("<ref name=\"boston-stats\" />"))
	}

	@Test
	fun formatSkaterRow_formatsPositiveAndNegativePlusMinusValues() {
		val positiveRow = formatter.formatSkaterRow(
				PrintableSkaterStats(
						name = "Avery",
						gamesPlayed = "10",
						goals = "2",
						assists = "3",
						points = "5",
						shots = "20",
						plusMinus = "2",
						penaltyMinutes = "8"
				)
		)
		val negativeRow = formatter.formatSkaterRow(
				PrintableSkaterStats(
						name = "Jordan",
						gamesPlayed = "10",
						goals = "2",
						assists = "3",
						points = "5",
						shots = "20",
						plusMinus = "-2",
						penaltyMinutes = "8"
				)
		)
		val neutralRow = formatter.formatSkaterRow(
				PrintableSkaterStats(
						name = "Morgan",
						gamesPlayed = "10",
						goals = "2",
						assists = "3",
						points = "5",
						shots = "20",
						plusMinus = "0",
						penaltyMinutes = "8"
				)
		)

		assertTrue(positiveRow.contains("{{sort|2|+2}}"))
		assertTrue(negativeRow.contains("{{sort|-2|–2}}"))
		assertTrue(neutralRow.contains("{{sort|0|0}}"))
		assertFalse(positiveRow.endsWith("\n"))
		assertFalse(negativeRow.endsWith("\n"))
		assertFalse(neutralRow.endsWith("\n"))
	}

	@Test
	fun formatGoalieTableHeader_includesGoalieMetadata() {
		val header = formatter.formatGoalieTableHeader()

		assertTrue(header.contains("{| class=\"wikitable sortable\" style=\"text-align:center\""))
		assertTrue(header.contains("border-top:#173F35 5px solid"))
		assertTrue(header.contains("<ref name=\"boston-goalie-stats\" />"))
		assertTrue(header.contains("{{abbr|SV%|Save percentage}}"))
	}

	@Test
	fun formatGoalieRow_usesWikiNameAndGoalieStats() {
		val row = formatter.formatGoalieRow(
				GoalieRow(
						name = "Chloe Aurard",
						gamesPlayed = "12",
						minutesPlayed = "720",
						wins = "8",
						losses = "3",
						otLosses = "1",
						shootoutLosses = "0",
						goalsAgainst = "25",
						goalsAgainstAverage = "2.08",
						shots = "350",
						savePercentage = ".920",
						shutouts = "2",
						goals = "0",
						assists = "1",
						penaltyMinutes = "4"
				)
		)

		assertTrue(row.contains("[[Chloé Aurard]]"))
		assertTrue(row.contains("| 12 || 720 || 8 || 3 || 1 || 0 || 25 || 2.08 || 350 || .920 || 2 || 0 || 1 || 4"))
		assertFalse(row.endsWith("\n"))
	}

	@Test
	fun formatSkaterRow_usesPlayerNameProcessorForWikiNameFormatting() {
		val row = formatter.formatSkaterRow(
				PrintableSkaterStats(
						name = "Clair Degeorge",
						gamesPlayed = "10",
						goals = "2",
						assists = "3",
						points = "5",
						shots = "20",
						plusMinus = "1",
						penaltyMinutes = "8"
				)
		)

		assertTrue(row.contains("[[Clair DeGeorge]]"))
	}
}
