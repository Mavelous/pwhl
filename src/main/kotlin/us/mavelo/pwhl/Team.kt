package us.mavelo.pwhl

enum class Team(val teamNum: Int, val shortName: String, val topColor: String = "#fff", val bottomColor: String = "#000") {
	BOSTON(1, "BOS", "#173F35", "#B5E3D8"),
	MINNESOTA(2, "MIN", "#250E62", "#A77BCA"),
	MONTREAL(3, "MTL", "#862633", "#041E42"),
	NEW_YORK(4, "NYC", "#00BFB3", "#041E42"),
	OTTAWA(5, "OTT", "#A6192E", "#4B4F54"),
	TORONTO(6, "TOR", "#0067B9", "#0C2340"),
	SEATTLE(8, "SEA", "#0C5256", "#E1DBC9"),
	VANCOUVER(9, "VAN", "#0F4777", "#EEE9D8"),
	DETROIT(10, "DET", "#000000", "#C0C0C0"),
	HAMILTON(11, "HAM", "#F1A40E", "#64111D"),
	VEGAS(12, "VGS", "#717237", "#FAAC2E"),
	SAN_JOSE(13, "SAN", "#F69245", "#0774CE");


	companion object {
		fun fromShortName(shortName: String): Team? {
			return values().find { it.shortName == shortName }
		}
	}
}
