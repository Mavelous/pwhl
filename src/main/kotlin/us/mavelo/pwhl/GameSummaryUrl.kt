package us.mavelo.pwhl

class GameSummaryUrl(private val gameId: Long) {
	fun getUrl(): String =
			"https://lscluster.hockeytech.com/feed/index.php" +
					"?feed=statviewfeed" +
					"&view=gameSummary" +
					"&game_id=$gameId" +
					"&key=446521baf8c38984&site_id=0" +
					"&client_code=pwhl" +
					"&lang=en" +
					"&league_id=" +
					"&callback=angular.callbacks._4"
}
