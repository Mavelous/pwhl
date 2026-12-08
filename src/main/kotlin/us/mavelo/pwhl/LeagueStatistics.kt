package us.mavelo.pwhl

data class ScoringLeader(
		val name: String,
		val teams: String,
		val gamesPlayed: Int,
		val goals: Int,
		val assists: Int,
		val points: Int,
		val plusMinus: Int,
		val penaltyMinutes: Int,
)

data class GoaltendingLeader(
		val name: String,
		val teams: String,
		val gamesPlayed: Int,
		val timeOnIce: String,
		val wins: Int,
		val losses: Int,
		val overtimeLosses: Int,
		val goalsAgainst: Int,
		val shutouts: Int,
		val savePercentage: String,
		val goalsAgainstAverage: String,
)

data class TeamAttendance(
		val team: String,
		val gamesPlayed: Int,
		val totalAttendance: Long,
		val averageAttendance: Long,
		val attendanceValues: List<Long>,
)
