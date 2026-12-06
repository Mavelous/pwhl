package us.mavelo.pwhl

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GameSummaryParserTest {
	private val response = """
        angular.callbacks._4({
          "details":{"id":364,"seasonId":"10","final":"1","GameDateISO8601":"2026-11-30T16:00:00-05:00"},
          "hasShootout":false,
          "homeTeam":{
            "info":{"id":8},"stats":{"goals":1},
            "skaters":[{"info":{"id":20,"firstName":"A","lastName":"Skater","position":"C"},
              "stats":{"goals":1,"assists":0,"points":1,"shots":3,"plusMinus":1,
                "penaltyMinutes":2,"hits":1,"blockedShots":0,"faceoffAttempts":4,"faceoffWins":2,"toi":"12:34"}}],
            "goalies":[{"info":{"id":21,"firstName":"H","lastName":"Goalie","position":"G"},
              "stats":{"timeOnIce":"60:00","shotsAgainst":20,"goalsAgainst":0,"saves":20}}],
            "goalieLog":[{"info":{"id":21},"result":"W"}]
          },
          "visitingTeam":{
            "info":{"id":13},"stats":{"goals":0},
            "skaters":[],
            "goalies":[{"info":{"id":22,"firstName":"V","lastName":"Goalie","position":"G"},
              "stats":{"timeOnIce":"60:00","shotsAgainst":30,"goalsAgainst":1,"saves":29}}],
            "goalieLog":[{"info":{"id":22},"result":"L"}]
          },
          "periods":[
            {"info":{"id":"3"},"goals":[
            ],"penalties":[
              {"takenBy":{"id":20},"isBench":false},
              {"takenBy":{"id":20},"isBench":true}
            ]},
            {"info":{"id":"4"},"goals":[
              {"scoredBy":{"id":20},"properties":{"isGameWinningGoal":"1"}}
            ]}
          ]
        })
    """.trimIndent()

	@Test
	fun parse_readsCompletedGameAndPlayerStatsFromJsonp() {
		val summary = GameSummaryParser().parse("$response;")

		assertEquals(364L, summary.gameId)
		assertEquals(10, summary.seasonId)
		assertEquals(8, summary.homeTeamNumber)
		assertEquals(13, summary.visitingTeamNumber)
		assertEquals(1, summary.homeGoals)
		assertEquals(0, summary.visitingGoals)
		assertEquals(3, summary.players.single { !it.isGoalie }.shots)
		assertEquals(754, summary.players.single { !it.isGoalie }.iceTimeSeconds)
		assertEquals(1, summary.players.single { !it.isGoalie }.penalties)
		assertEquals(1, summary.players.single { !it.isGoalie }.gameWinningGoals)
		assertEquals(1, summary.players.single { !it.isGoalie }.overtimeGoals)
		assertEquals("W", summary.players.single { it.playerId == "21" }.goalieResult)
		assertEquals("OTL", summary.players.single { it.playerId == "22" }.goalieResult)
	}

	@Test
	fun parse_rejectsGamesThatAreNotFinal() {
		val notFinal = response.replace("\"final\":\"1\"", "\"final\":\"0\"")

		assertFailsWith<IllegalArgumentException> { GameSummaryParser().parse(notFinal) }
	}

	@Test
	fun parse_preservesOvertimeAndShootoutLossResultsFromGoalieLog() {
		val responseWithOvertimeAndShootoutLosses = response
				.replace("\"result\":\"W\"", "\"result\":\"OTL\"")
				.replace("\"result\":\"L\"", "\"result\":\"SOL\"")

		val summary = GameSummaryParser().parse(responseWithOvertimeAndShootoutLosses)

		assertEquals("OTL", summary.players.single { it.playerId == "21" }.goalieResult)
		assertEquals("SOL", summary.players.single { it.playerId == "22" }.goalieResult)
	}
}
