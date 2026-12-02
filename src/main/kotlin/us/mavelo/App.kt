package us.mavelo

import kotlinx.serialization.json.Json
import org.flywaydb.core.Flyway
import us.mavelo.config.DatabaseConfigLoader
import us.mavelo.formatting.PlayerNameProcessor
import us.mavelo.formatting.WikiTableFormatter
import us.mavelo.pwhl.GoalieUrl
import us.mavelo.pwhl.Season
import us.mavelo.pwhl.SkaterUrl
import us.mavelo.pwhl.Team
import us.mavelo.pwhl.json.goalie.GoalieSections
import us.mavelo.pwhl.json.skater.PrintableSkaterStats
import us.mavelo.pwhl.json.skater.SkaterSections
import us.mavelo.pwhl.json.skater.headers.Position
import java.lang.Integer.valueOf
import java.net.URI
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class App {
}

fun main(args: Array<String>) {
	initializeDatabase()

	displayStatsForTeams(args)
}

fun initializeDatabase() {
	val configLoader = DatabaseConfigLoader()
	val validatedConfig = configLoader.validateRequiredProperties(configLoader.loadDatabaseProperties())

	val flyway = Flyway.configure()
			.dataSource(validatedConfig.url, validatedConfig.username, validatedConfig.password)
			.load()

	flyway.migrate()
}

fun loadDatabaseProperties(): Map<String, String> {
	Class.forName("org.postgresql.Driver")
	return DatabaseConfigLoader().loadDatabaseProperties()
}

fun displayStatsForTeams(args: Array<String>) {
	val currentSeason: Season = Season.SEASON_2026_27_REGULAR_SEASON
	val teams: List<Team> = getTeamsFromArgs(args)

	for (team in teams) {
		printSkaterStats(team, currentSeason)
		printGoalieStats(team, currentSeason)
		println("\n")
	}
}

fun getTeamsFromArgs(args: Array<String>): List<Team> {
	return if (args.isEmpty()) {
		Team.entries.toList()
	} else {
		Team.entries.filter { team ->
			team.shortName == args.find { it.uppercase() == team.shortName }
		}
	}
}

private fun printSkaterStats(team: Team, currentSeason: Season) {
	printTeamHeader(team)

	val skaterStats: ArrayList<PrintableSkaterStats> = collectSortedSkaters(team, currentSeason)
	val formatter = WikiTableFormatter(team, currentSeason)

	println(formatter.formatSkaterTableHeader())

	skaterStats.forEach { stats ->
		println(formatter.formatSkaterRow(stats))
	}
	println("|}")
}

fun printGoalieStats(team: Team, currentSeason: Season) {
	println("\n===Goaltenders===\n")

	val formatter = WikiTableFormatter(team, currentSeason)
	val url = URI(GoalieUrl(currentSeason).getStatsUrl(team.teamNum)).toURL()
	val text = url.readText()
			.drop(2)
			.dropLast(2)
			.replace("\"prop\":[]", "\"prop\":{}")
			.replace("\"minutes_played\":(\\d+)".toRegex(), "\"minutes_played\": \"$1\"")
			.replace("\"shutouts\":(\\d+)".toRegex(), "\"shutouts\": \"$1\"")
	val format = Json { isLenient = true }
	val sections: GoalieSections = format.decodeFromString<GoalieSections>(text)
	val namesNotToPrint = arrayOf(
			"Empty Net ",
			"Totals "
	)
	println(formatter.formatGoalieTableHeader())

	sections.sections[0].data.forEach {
		val goalie = it.row

		if (goalie != null && goalie.name !in namesNotToPrint && goalie.active == "1") {
			println(formatter.formatGoalieRow(goalie))
		}
	}

	println("|}")
}

private fun collectSortedSkaters(team: Team, currentSeason: Season): ArrayList<PrintableSkaterStats> {
	val url = URI(SkaterUrl(currentSeason).getStatsUrl(team.teamNum)).toURL()
	val jsonFromUrl = url.readText().drop(2).dropLast(2)
	val format = Json { isLenient = true }
	val sections: SkaterSections = format.decodeFromString<SkaterSections>(jsonFromUrl)
	var skaterStats: ArrayList<PrintableSkaterStats> = arrayListOf()

	sections.sections[0].data.forEach { it ->
		if (it.teams != null && it.teams!!.isNotEmpty()) {
			if (it.row!!.position != Position.GOALIE) {
				if (it.teams!!.find { player -> player.active == "1" } != null) {
					val teamStats = it.teams!!.find { player -> player.active == "1" }!!
					skaterStats.add(PrintableSkaterStats(teamStats, it.row!!.name!!))
				}
			}
		} else {
			if (it.row!!.position != Position.GOALIE && it.row!!.active == "1") {
				skaterStats.add(PrintableSkaterStats(it.row!!))
			}
		}
	}

	skaterStats.sortByDescending { it -> valueOf(it.goals) }
	skaterStats.sortByDescending { it -> valueOf(it.points) }

	return skaterStats
}


private fun printTeamHeader(team: Team) {
	println("****************")
	println("[${team}]")
	println("****************")

	val formatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy")
	val currentDate = LocalDateTime.now().format(formatter)
	println("""==Player statistics==

{{Updated|${currentDate}}}<ref name="${team.toString().lowercase()}-stats" />

===Skaters===
""")
}

fun getWikiName(name: String?): String? {
	return PlayerNameProcessor().processWikiName(name)
}

