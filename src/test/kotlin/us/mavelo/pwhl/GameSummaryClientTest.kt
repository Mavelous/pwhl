package us.mavelo.pwhl

import java.io.ByteArrayInputStream
import java.io.IOException
import java.net.URI
import java.net.URL
import java.net.URLConnection
import java.nio.charset.StandardCharsets.UTF_8
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GameSummaryClientTest {
    @Test
    fun fetch_requestsGameSummaryAndParsesUtf8Response() {
        val connection = StubConnection(response.toByteArray(UTF_8))
        var requestedUrl: URL? = null
        val client = GameSummaryClient(openConnection = {
            requestedUrl = it
            connection
        })

        val summary = client.fetch(364)

        assertEquals(GameSummaryUrl(364).getUrl(), requestedUrl.toString())
        assertEquals(15_000, connection.connectTimeout)
        assertEquals(30_000, connection.readTimeout)
        assertEquals(364L, summary.gameId)
        assertEquals(10, summary.seasonId)
        assertEquals("Zoë Player", summary.players.single().name)
        assertTrue(connection.inputStreamClosed)
    }

    @Test
    fun fetch_rejectsNonPositiveGameIdsWithoutOpeningConnection() {
        var opened = false
        val client = GameSummaryClient(openConnection = {
            opened = true
            StubConnection(response.toByteArray(UTF_8))
        })

        assertFailsWith<IllegalArgumentException> { client.fetch(0) }
        assertFailsWith<IllegalArgumentException> { client.fetch(-1) }
        assertEquals(false, opened)
    }

    @Test
    fun fetch_propagatesParserErrors() {
        val client = GameSummaryClient(openConnection = {
            StubConnection("""{"not":"a game summary"}""".toByteArray(UTF_8))
        })

        assertFailsWith<IllegalStateException> { client.fetch(364) }
    }

    @Test
    fun fetch_propagatesNetworkErrors() {
        val client = GameSummaryClient(openConnection = {
            StubConnection(failure = IOException("connection failed"))
        })

        val exception = assertFailsWith<IOException> { client.fetch(364) }
        assertEquals("connection failed", exception.message)
    }

    private class StubConnection(
        private val response: ByteArray = byteArrayOf(),
        private val failure: IOException? = null
    ) : URLConnection(URI("https://example.test/").toURL()) {
        var inputStreamClosed = false
            private set

        override fun connect() = Unit

        override fun getInputStream() = failure?.let { throw it } ?: object : ByteArrayInputStream(response) {
            override fun close() {
                inputStreamClosed = true
                super.close()
            }
        }
    }

    private companion object {
        val response = """
            angular.callbacks._4({
              "details":{"id":364,"seasonId":"10","final":"1"},
              "homeTeam":{
                "info":{"id":8},"stats":{"goals":1},
                "skaters":[{"info":{"id":20,"firstName":"Zoë","lastName":"Player","position":"C"},
                  "stats":{"goals":1,"assists":0,"points":1,"shots":2,"plusMinus":1,
                    "penaltyMinutes":0,"hits":0,"blockedShots":0,"faceoffAttempts":0,
                    "faceoffWins":0,"toi":"12:34"}}],
                "goalies":[]
              },
              "visitingTeam":{"info":{"id":13},"stats":{"goals":0},"skaters":[],"goalies":[]}
            })
        """.trimIndent()
    }
}
