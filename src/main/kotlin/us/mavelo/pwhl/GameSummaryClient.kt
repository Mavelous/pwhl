package us.mavelo.pwhl

import java.net.URI
import java.net.URL
import java.net.URLConnection
import java.nio.charset.StandardCharsets.UTF_8

class GameSummaryClient(
    private val parser: GameSummaryParser = GameSummaryParser(),
    private val openConnection: (URL) -> URLConnection = URL::openConnection
) {
    fun fetch(gameId: Long): GameSummary {
        require(gameId > 0) { "Game id must be positive" }
        val connection = openConnection(URI(GameSummaryUrl(gameId).getUrl()).toURL()).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        val response = connection.getInputStream().bufferedReader(UTF_8).use { it.readText() }
        return parser.parse(response)
    }
}
