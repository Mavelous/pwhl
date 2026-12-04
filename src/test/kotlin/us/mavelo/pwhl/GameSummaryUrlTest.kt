package us.mavelo.pwhl

import kotlin.test.Test
import kotlin.test.assertTrue

class GameSummaryUrlTest {
    @Test
    fun getUrl_containsGameSummaryFeedAndRequestedGameId() {
        val url = GameSummaryUrl(364).getUrl()

        assertTrue(url.contains("feed=statviewfeed"))
        assertTrue(url.contains("view=gameSummary"))
        assertTrue(url.contains("game_id=364"))
        assertTrue(url.contains("client_code=pwhl"))
    }
}
