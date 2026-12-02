package us.mavelo.pwhl

import kotlin.test.Test
import kotlin.test.assertEquals

class TeamTest {
	@Test
	fun allTeamsExist() {
		assertEquals(12, Team.entries.size)
	}

	@Test
	fun boston() {
		assertEquals(1, Team.BOSTON.teamNum)
		assertEquals("BOS", Team.BOSTON.shortName)
		assertEquals("#173F35", Team.BOSTON.topColor)
		assertEquals("#B5E3D8", Team.BOSTON.bottomColor)
		assertEquals("boston", Team.BOSTON.toString().lowercase())
		assertEquals(Team.BOSTON, Team.fromShortName("BOS"))
	}

	@Test
	fun minnesota() {
		assertEquals(2, Team.MINNESOTA.teamNum)
		assertEquals("MIN", Team.MINNESOTA.shortName)
		assertEquals("#250E62", Team.MINNESOTA.topColor)
		assertEquals("#A77BCA", Team.MINNESOTA.bottomColor)
		assertEquals("minnesota", Team.MINNESOTA.toString().lowercase())
		assertEquals(Team.MINNESOTA, Team.fromShortName("MIN"))
	}

	@Test
	fun montreal() {
		assertEquals(3, Team.MONTREAL.teamNum)
		assertEquals("MTL", Team.MONTREAL.shortName)
		assertEquals("#862633", Team.MONTREAL.topColor)
		assertEquals("#041E42", Team.MONTREAL.bottomColor)
		assertEquals("montreal", Team.MONTREAL.toString().lowercase())
		assertEquals(Team.MONTREAL, Team.fromShortName("MTL"))
	}

	@Test
	fun newYork() {
		assertEquals(4, Team.NEW_YORK.teamNum)
		assertEquals("NYC", Team.NEW_YORK.shortName)
		assertEquals("#00BFB3", Team.NEW_YORK.topColor)
		assertEquals("#041E42", Team.NEW_YORK.bottomColor)
		assertEquals("new_york", Team.NEW_YORK.toString().lowercase())
		assertEquals(Team.NEW_YORK, Team.fromShortName("NYC"))
	}

	@Test
	fun ottawa() {
		assertEquals(5, Team.OTTAWA.teamNum)
		assertEquals("OTT", Team.OTTAWA.shortName)
		assertEquals("#A6192E", Team.OTTAWA.topColor)
		assertEquals("#4B4F54", Team.OTTAWA.bottomColor)
		assertEquals("ottawa", Team.OTTAWA.toString().lowercase())
		assertEquals(Team.OTTAWA, Team.fromShortName("OTT"))
	}

	@Test
	fun toronto() {
		assertEquals(6, Team.TORONTO.teamNum)
		assertEquals("TOR", Team.TORONTO.shortName)
		assertEquals("#0067B9", Team.TORONTO.topColor)
		assertEquals("#0C2340", Team.TORONTO.bottomColor)
		assertEquals("toronto", Team.TORONTO.toString().lowercase())
		assertEquals(Team.TORONTO, Team.fromShortName("TOR"))
	}

	@Test
	fun seattle() {
		assertEquals(8, Team.SEATTLE.teamNum)
		assertEquals("SEA", Team.SEATTLE.shortName)
		assertEquals("#0C5256", Team.SEATTLE.topColor)
		assertEquals("#E1DBC9", Team.SEATTLE.bottomColor)
		assertEquals("seattle", Team.SEATTLE.toString().lowercase())
		assertEquals(Team.SEATTLE, Team.fromShortName("SEA"))
	}

	@Test
	fun vancouver() {
		assertEquals(9, Team.VANCOUVER.teamNum)
		assertEquals("VAN", Team.VANCOUVER.shortName)
		assertEquals("#0F4777", Team.VANCOUVER.topColor)
		assertEquals("#EEE9D8", Team.VANCOUVER.bottomColor)
		assertEquals("vancouver", Team.VANCOUVER.toString().lowercase())
		assertEquals(Team.VANCOUVER, Team.fromShortName("VAN"))
	}

	@Test
	fun detroit() {
		assertEquals(10, Team.DETROIT.teamNum)
		assertEquals("DET", Team.DETROIT.shortName)
		assertEquals("#000000", Team.DETROIT.topColor)
		assertEquals("#C0C0C0", Team.DETROIT.bottomColor)
		assertEquals("detroit", Team.DETROIT.toString().lowercase())
		assertEquals(Team.DETROIT, Team.fromShortName("DET"))
	}

	@Test
	fun hamilton() {
		assertEquals(11, Team.HAMILTON.teamNum)
		assertEquals("HAM", Team.HAMILTON.shortName)
		assertEquals("#F1A40E", Team.HAMILTON.topColor)
		assertEquals("#64111D", Team.HAMILTON.bottomColor)
		assertEquals("hamilton", Team.HAMILTON.toString().lowercase())
		assertEquals(Team.HAMILTON, Team.fromShortName("HAM"))
	}

	@Test
	fun vegas() {
		assertEquals(12, Team.VEGAS.teamNum)
		assertEquals("VGS", Team.VEGAS.shortName)
		assertEquals("#717237", Team.VEGAS.topColor)
		assertEquals("#FAAC2E", Team.VEGAS.bottomColor)
		assertEquals("vegas", Team.VEGAS.toString().lowercase())
		assertEquals(Team.VEGAS, Team.fromShortName("VGS"))
	}

	@Test
	fun sanJose() {
		assertEquals(13, Team.SAN_JOSE.teamNum)
		assertEquals("SAN", Team.SAN_JOSE.shortName)
		assertEquals("#F69245", Team.SAN_JOSE.topColor)
		assertEquals("#0774CE", Team.SAN_JOSE.bottomColor)
		assertEquals("san_jose", Team.SAN_JOSE.toString().lowercase())
		assertEquals(Team.SAN_JOSE, Team.fromShortName("SAN"))
	}

}
