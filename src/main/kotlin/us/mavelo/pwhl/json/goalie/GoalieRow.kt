package us.mavelo.pwhl.json.goalie

data class GoalieRow(

		var name: String? = null,
		var gamesPlayed: String? = null,
		var minutesPlayed: String? = null,
		var shots: String? = null,
		var savePercentage: String? = null,
		var goalsAgainst: String? = null,
		var shutouts: String? = null,
		var wins: String? = null,
		var losses: String? = null,
		var otLosses: String? = null,
		var shootoutLosses: String? = null,
		var goals: String? = null,
		var assists: String? = null,
		var penaltyMinutes: String? = null,
		var goalsAgainstAverage: String? = null
) {
	val safeShootoutLosses: String?
		get() = if (shootoutLosses == null) "0" else shootoutLosses
}
