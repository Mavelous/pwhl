package us.mavelo.pwhl

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

data class GameSummary(
    val gameId: Long,
    val seasonId: Int,
    val gameDate: String?,
    val homeTeamNumber: Int,
    val visitingTeamNumber: Int,
    val homeGoals: Int,
    val visitingGoals: Int,
    val rawJson: String,
    val players: List<GamePlayerSummary>
)

data class GamePlayerSummary(
    val playerId: String,
    val name: String,
    val position: String?,
    val teamNumber: Int,
    val isGoalie: Boolean,
    val goals: Int,
    val assists: Int,
    val points: Int,
    val shots: Int,
    val plusMinus: Int,
    val penaltyMinutes: Int,
    val hits: Int,
    val blockedShots: Int,
    val faceoffAttempts: Int,
    val faceoffWins: Int,
    val saves: Int,
    val shotsAgainst: Int,
    val goalsAgainst: Int,
    val iceTimeSeconds: Int,
    val goalieResult: String?
)

class GameSummaryParser {
    fun parse(response: String): GameSummary {
        val jsonText = response.trim().removeSuffix(";").trim().let {
            if (it.startsWith("{")) {
                it
            } else {
                require('(' in it && it.endsWith(')')) { "Game summary response is not valid JSONP" }
                it.substringAfter('(').substringBeforeLast(')')
            }
        }
        val root = Json.parseToJsonElement(jsonText).jsonObject
        val details = root.objectValue("details")
        require(details.stringValue("final") == "1") {
            "Game ${details.stringValue("id")} is not final"
        }

        val gameId = details.stringValue("id")?.toLongOrNull()
            ?: error("Game summary is missing a valid game id")
        val seasonId = details.stringValue("seasonId")?.toIntOrNull()
            ?: error("Game $gameId summary is missing a valid season id")
        val homeTeam = root.objectValue("homeTeam")
        val visitingTeam = root.objectValue("visitingTeam")
        val homeInfo = homeTeam.objectValue("info")
        val visitingInfo = visitingTeam.objectValue("info")
        val homeTeamNumber = homeInfo.stringValue("id")?.toIntOrNull()
            ?: error("Game $gameId summary is missing the home team id")
        val visitingTeamNumber = visitingInfo.stringValue("id")?.toIntOrNull()
            ?: error("Game $gameId summary is missing the visiting team id")
        val homeGoals = homeTeam.objectValue("stats").intValue("goals")
        val visitingGoals = visitingTeam.objectValue("stats").intValue("goals")
        val hasShootout = root["hasShootout"].stringValue() == "true"
        val lastPeriod = root.arrayValue("periods")
            .mapNotNull { it.jsonObjectOrNull()?.get("info")?.jsonObjectOrNull()?.stringValue("id")?.toIntOrNull() }
            .maxOrNull() ?: 3

        val playerLines = mutableListOf<GamePlayerSummary>()
        listOf(
            Triple(homeTeamNumber, homeTeam, true),
            Triple(visitingTeamNumber, visitingTeam, false)
        ).forEach { (teamNumber, team, isHome) ->
            team.playerArray("skaters").forEach { player ->
                playerLines += player.toPlayerSummary(teamNumber, isGoalie = false)
            }

            val goalieResults = team.arrayValue("goalieLog")
                .mapNotNull { entry ->
                    val goalie = entry.jsonObjectOrNull() ?: return@mapNotNull null
                    val id = goalie.objectValue("info").stringValue("id")
                    val result = goalie.stringValue("result")
                    if (result.isNullOrBlank()) null else id to result
                }.toMap()
            team.playerArray("goalies").forEach { player ->
                val parsed = player.toPlayerSummary(teamNumber, isGoalie = true)
                val teamLost = if (isHome) homeGoals < visitingGoals else visitingGoals < homeGoals
                val loggedResult = goalieResults[parsed.playerId]
                val outcome = when {
                    loggedResult == "W" || loggedResult == "OTL" || loggedResult == "SOL" -> loggedResult
                    loggedResult == "L" && teamLost && hasShootout -> "SOL"
                    loggedResult == "L" && teamLost && lastPeriod > 3 -> "OTL"
                    loggedResult == "L" && teamLost -> "L"
                    loggedResult != null -> null
                    else -> null
                }
                playerLines += parsed.copy(goalieResult = outcome)
            }
        }

        require(playerLines.isNotEmpty()) { "Game $gameId summary contains no player statistics" }
        return GameSummary(
            gameId = gameId,
            seasonId = seasonId,
            gameDate = details.stringValue("GameDateISO8601"),
            homeTeamNumber = homeTeamNumber,
            visitingTeamNumber = visitingTeamNumber,
            homeGoals = homeGoals,
            visitingGoals = visitingGoals,
            rawJson = jsonText,
            players = playerLines
        )
    }

    private fun JsonObject.objectValue(key: String): JsonObject =
        this[key] as? JsonObject ?: error("Game summary is missing '$key'")

    private fun JsonObject.arrayValue(key: String): JsonArray =
        when (val value = this[key]) {
            null -> JsonArray(emptyList())
            is JsonArray -> value
            else -> error("Game summary field '$key' must be an array")
        }

    private fun JsonObject.playerArray(key: String): List<JsonObject> =
        arrayValue(key).map {
            it as? JsonObject ?: error("Game summary field '$key' contains an invalid player")
        }

    private fun JsonElement.jsonObjectOrNull(): JsonObject? = this as? JsonObject

    private fun JsonElement?.stringValue(): String? =
        (this as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.stringValue(key: String): String? = this[key].stringValue()

    private fun JsonObject.intValue(key: String): Int {
        val value = stringValue(key) ?: return 0
        return value.toIntOrNull() ?: error("Game summary field '$key' is not an integer")
    }

    private fun JsonObject.toPlayerSummary(teamNumber: Int, isGoalie: Boolean): GamePlayerSummary {
        val info = objectValue("info")
        val stats = objectValue("stats")
        val firstName = info.stringValue("firstName").orEmpty()
        val lastName = info.stringValue("lastName").orEmpty()
        val playerId = info.stringValue("id")
            ?: error("Game summary player is missing an id")
        val time = stats.stringValue("timeOnIce") ?: stats.stringValue("toi")
        return GamePlayerSummary(
            playerId = playerId,
            name = listOf(firstName, lastName).filter(String::isNotBlank).joinToString(" "),
            position = info.stringValue("position"),
            teamNumber = teamNumber,
            isGoalie = isGoalie,
            goals = stats.intValue("goals"),
            assists = stats.intValue("assists"),
            points = stats.intValue("points"),
            shots = stats.intValue("shots"),
            plusMinus = stats.intValue("plusMinus"),
            penaltyMinutes = stats.intValue("penaltyMinutes"),
            hits = stats.intValue("hits"),
            blockedShots = stats.intValue("blockedShots"),
            faceoffAttempts = stats.intValue("faceoffAttempts"),
            faceoffWins = stats.intValue("faceoffWins"),
            saves = stats.intValue("saves"),
            shotsAgainst = stats.intValue("shotsAgainst"),
            goalsAgainst = stats.intValue("goalsAgainst"),
            iceTimeSeconds = time?.toSeconds() ?: 0,
            goalieResult = null
        )
    }

    private fun String.toSeconds(): Int {
        val parts = split(':')
        require(parts.size == 2) { "Invalid game-summary ice time: $this" }
        val minutes = parts[0].toIntOrNull()
            ?: error("Invalid game-summary ice time: $this")
        val seconds = parts[1].toIntOrNull()
            ?: error("Invalid game-summary ice time: $this")
        require(seconds in 0..59) { "Invalid game-summary ice time: $this" }
        return minutes * 60 + seconds
    }
}
