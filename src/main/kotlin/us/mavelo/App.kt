package us.mavelo

import org.flywaydb.core.Flyway
import us.mavelo.config.DatabaseConfigLoader
import us.mavelo.formatting.LeagueStatisticsFormatter
import us.mavelo.formatting.PlayerNameProcessor
import us.mavelo.formatting.WikiTableFormatter
import us.mavelo.persistence.GameSummaryRepository
import us.mavelo.pwhl.GameSummaryClient
import us.mavelo.pwhl.Season
import us.mavelo.pwhl.Team
import java.sql.DriverManager
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.system.exitProcess

class App {
}

fun main(args: Array<String>) {
	initializeDatabase()

	when (args.firstOrNull()) {
		"ingest" -> ingestGameSummaries(args.drop(1))
		"wiki" -> displayWikiOutput(args.drop(1))
		"milestones" -> displayMilestoneOutput(args.drop(1))
		"stats" -> displayLeagueStatistics(args.drop(1))
		else -> displayWikiOutput(args.toList())
	}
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
	displayStatsForTeams(args, Season.SEASON_2026_27_REGULAR_SEASON)
}

private fun displayWikiOutput(arguments: List<String>) {
	val seasonId = arguments.firstOrNull()?.toIntOrNull()
	val season = if (seasonId == null) {
		Season.SEASON_2026_27_REGULAR_SEASON
	} else {
		Season.entries.find { it.id == seasonId }
				?: throw IllegalArgumentException("Unknown season id: $seasonId")
	}
	val teamArguments = if (seasonId == null) arguments else arguments.drop(1)
	displayStatsForTeams(teamArguments.toTypedArray(), season)
}

private fun displayMilestoneOutput(arguments: List<String>) {
	val teams = getRequestedTeams(arguments)
	val season = Season.SEASON_2026_27_REGULAR_SEASON
	val repository = gameSummaryRepository()

	teams.forEach { team ->
		println("[${team.shortName}]")
		println(WikiTableFormatter(team, season).formatMilestones(repository.loadMilestones(team.teamNum, season.id)))
		println()
	}
}

private fun displayLeagueStatistics(arguments: List<String>) {
	require(arguments.size <= 1) { "Provide at most one season id" }
	val seasonId = arguments.firstOrNull()?.toIntOrNull()
	require(arguments.isEmpty() || seasonId != null) { "Invalid season id: ${arguments.first()}" }
	val season = if (seasonId == null) {
		Season.SEASON_2026_27_REGULAR_SEASON
	} else {
		Season.entries.find { it.id == seasonId }
				?: throw IllegalArgumentException("Unknown season id: $seasonId")
	}
	val repository = gameSummaryRepository()
	println(
			LeagueStatisticsFormatter(season).format(
					repository.loadScoringLeaders(season.id),
					repository.loadGoaltendingLeaders(season.id),
					repository.loadAttendance(season.id)
			)
	)
}

internal fun getRequestedTeams(shortNames: List<String>): List<Team> {
	require(shortNames.isNotEmpty()) { "Provide at least one team short name" }
	return shortNames.map { shortName ->
		Team.entries.firstOrNull { it.shortName.equals(shortName, ignoreCase = true) }
				?: throw IllegalArgumentException("Unknown team short name: $shortName")
	}.distinct()
}

private fun displayStatsForTeams(args: Array<String>, currentSeason: Season) {
	val teams: List<Team> = getTeamsFromArgs(args)
	if (teams.isEmpty()) return
	val repository = gameSummaryRepository()

	for (team in teams) {
		printTeamHeader(team)
		val formatter = WikiTableFormatter(team, currentSeason)
		println(formatter.formatSkaterTableHeader())
		repository.loadSkaters(team.teamNum, currentSeason.id).forEach {
			println(formatter.formatSkaterRow(it))
		}
		println("|}")
		println("\n===Goaltenders===\n")
		println(formatter.formatGoalieTableHeader())
		repository.loadGoalies(team.teamNum, currentSeason.id).forEach {
			println(formatter.formatGoalieRow(it))
		}
		println("|}")
		println()
		println(formatter.formatMilestones(repository.loadMilestones(team.teamNum, currentSeason.id)))
		println("\n")
	}
}

private fun ingestGameSummaries(gameIds: List<String>) {
	val continueOnError = gameIds.firstOrNull() == "--continue-on-error"
	val ids = if (continueOnError) gameIds.drop(1) else gameIds
	val client = GameSummaryClient()
	val repository = gameSummaryRepository()
	val failures = ingestGameIds(ids, continueOnError) { gameId ->
		val summary = client.fetch(gameId)
		repository.save(summary)
		println("Stored completed game ${summary.gameId} (season ${summary.seasonId})")
	}
	if (failures.isNotEmpty()) {
		System.err.println("Ingestion failed for ${failures.size} game(s): ${failures.joinToString(", ")}")
		exitProcess(1)
	}
}

internal fun ingestGameIds(
		gameIds: List<String>,
		continueOnError: Boolean,
		ingest: (Long) -> Unit,
): List<Long> {
	require(gameIds.isNotEmpty()) { "Provide at least one completed game id to ingest" }
	val parsedIds = gameIds.map { rawId ->
		val gameId = rawId.toLongOrNull()
				?: throw IllegalArgumentException("Invalid game id: $rawId")
		require(gameId > 0) { "Game id must be positive: $rawId" }
		gameId
	}
	val failedIds = mutableListOf<Long>()
	parsedIds.forEach { gameId ->
		try {
			ingest(gameId)
		} catch (exception: Exception) {
			if (!continueOnError) throw exception
			failedIds += gameId
			System.err.println("Failed to ingest game $gameId: ${exception.message ?: exception.javaClass.simpleName}")
		}
	}
	return failedIds
}

private fun gameSummaryRepository(): GameSummaryRepository {
	val config = DatabaseConfigLoader().loadDatabaseProperties()
	val validatedConfig = DatabaseConfigLoader().validateRequiredProperties(config)
	return GameSummaryRepository {
		DriverManager.getConnection(validatedConfig.url, validatedConfig.username, validatedConfig.password)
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
