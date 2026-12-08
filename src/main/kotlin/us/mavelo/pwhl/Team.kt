package us.mavelo.pwhl

enum class Team(
		val teamNum: Int,
		val shortName: String,
		val topColor: String = "#fff",
		val bottomColor: String = "#000",
		val wikiName: String,
		val wikiLabel: String,
) {
	BOSTON(1, "BOS", "#173F35", "#B5E3D8", "Boston Fleet", "Boston"),
	MINNESOTA(2, "MIN", "#250E62", "#A77BCA", "Minnesota Frost", "Minnesota"),
	MONTREAL(3, "MTL", "#862633", "#041E42", "Montreal Victoire", "Montreal"),
	NEW_YORK(4, "NYC", "#00BFB3", "#041E42", "New York Sirens", "New York"),
	OTTAWA(5, "OTT", "#A6192E", "#4B4F54", "Ottawa Charge", "Ottawa"),
	TORONTO(6, "TOR", "#0067B9", "#0C2340", "Toronto Sceptres", "Toronto"),
	SEATTLE(8, "SEA", "#0C5256", "#E1DBC9", "Seattle Torrent", "Seattle"),
	VANCOUVER(9, "VAN", "#0F4777", "#EEE9D8", "Vancouver Goldeneyes", "Vancouver"),
	DETROIT(10, "DET", "#000000", "#C0C0C0", "Detroit Clutch", "Detroit"),
	HAMILTON(11, "HAM", "#F1A40E", "#64111D", "Hamilton Havoc", "Hamilton"),
	VEGAS(12, "VGS", "#717237", "#FAAC2E", "Vegas Vanguards", "Vegas"),
	SAN_JOSE(13, "SAN", "#F69245", "#0774CE", "San Jose Sea Lions", "San Jose");

	companion object {
		fun fromShortName(shortName: String): Team? {
			return values().find { it.shortName == shortName }
		}
	}
}
