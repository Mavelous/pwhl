package us.mavelo

import us.mavelo.pwhl.Team
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AppTest {

	@Test
	fun getTeamsFromArgs_withNoArgs_returnsAllTeams() {
		val teams = getTeamsFromArgs(arrayOf())
		assertEquals(12, teams.size)
	}

	@Test
	fun getTeamsFromArgs_withArgs_returnsTeams() {
		val teams = getTeamsFromArgs(arrayOf("MIN", "VAN", "BOS"))
		assertEquals(3, teams.size)
		assertEquals(Team.BOSTON, teams[0])
		assertEquals(Team.MINNESOTA, teams[1])
		assertEquals(Team.VANCOUVER, teams[2])
	}

	@Test
	fun getTeamFromArgs_withInvalidArg_returnsEmptyList() {
		val teams = getTeamsFromArgs(arrayOf("ABC", "DEF"))
		assertEquals(0, teams.size)
	}

	@Test
	fun getTeamFromArgs_withSomeInvalidArgs_returnsValidTeamsOnly() {
		val teams = getTeamsFromArgs(arrayOf("MIN", "ABC", "SEA", "DEF"))
		assertEquals(2, teams.size)
		assertEquals(Team.MINNESOTA, teams[0])
		assertEquals(Team.SEATTLE, teams[1])
	}

	@Test
	fun getRequestedTeams_acceptsOneOrMoreCaseInsensitiveShortNames() {
		assertEquals(
				listOf(Team.MINNESOTA, Team.TORONTO),
				getRequestedTeams(listOf("min", "TOR"))
		)
	}

	@Test
	fun getRequestedTeams_rejectsMissingOrUnknownShortNames() {
		assertFailsWith<IllegalArgumentException> { getRequestedTeams(emptyList()) }
		assertFailsWith<IllegalArgumentException> { getRequestedTeams(listOf("ABC")) }
	}

	@Test
	fun getWikiName_delegatesToProcessor_returnsSameNameWhenUnknown() {
		val input = "Some Unknown Player"
		assertEquals(input, getWikiName(input))
	}

	@Test
	fun ingestGameIds_continuesAfterFailureAndReturnsFailedGameIds() {
		val attemptedIds = mutableListOf<Long>()

		val failures = ingestGameIds(
				gameIds = listOf("212", "213", "214"),
				continueOnError = true
		) { gameId ->
			attemptedIds += gameId
			if (gameId == 213L) throw IllegalStateException("game summary unavailable")
		}

		assertEquals(listOf(212L, 213L, 214L), attemptedIds)
		assertEquals(listOf(213L), failures)
	}

	@Test
	fun ingestGameIds_withoutContinueFlagStopsAtFirstFailure() {
		val attemptedIds = mutableListOf<Long>()

		assertFailsWith<IllegalStateException> {
			ingestGameIds(listOf("212", "213", "214"), continueOnError = false) { gameId ->
				attemptedIds += gameId
				if (gameId == 213L) throw IllegalStateException("game summary unavailable")
			}
		}

		assertEquals(listOf(212L, 213L), attemptedIds)
	}

	@Test
	fun ingestGameIds_validatesAllIdsBeforeIngestingAny() {
		val attemptedIds = mutableListOf<Long>()

		assertFailsWith<IllegalArgumentException> {
			ingestGameIds(listOf("212", "not-an-id", "214"), continueOnError = true) {
				attemptedIds += it
			}
		}

		assertEquals(emptyList(), attemptedIds)
	}
}
