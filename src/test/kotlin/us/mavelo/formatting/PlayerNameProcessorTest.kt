package us.mavelo.formatting

import us.mavelo.config.PlayerNameMappings
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerNameProcessorTest {

	private val processor = PlayerNameProcessor()

	@Test
	fun processWikiName_returnsDabNameFormat() {
		val dabNames = arrayOf(
				"Abby Cook",
				"Brittany Howard",
				"Claire Thompson",
				"Emily Brown",
				"Emily Clark",
				"Grace Elliott",
				"Hannah Miller",
				"Kateřina Mrázová",
				"Lucy Morgan",
				"Maeve Kelly",
				"Maggie Flaherty",
				"Maureen Murphy",
				"Sammy Davis",
				"Sara Stewart",
				"Taylor Baker",
				"Taylor House",
		)

		assertEquals(dabNames.toSet(), PlayerNameMappings.NAMES_REQUIRING_DISAMBIGUATION)
		for (name in dabNames) {
			val expected = "$name (ice hockey)|$name"
			assertEquals(expected, processor.processWikiName(name))
		}
	}

	@Test
	fun processWikiName_returnsCorrectWikiName() {
		val inputs = arrayOf(
				"Clair Degeorge",
				"Daria Gredzen",
				"Jessica Digirolamo",
				"Kelly Ann Nadeau",
				"Kathryn Reilly",
				"KK Harvey",
				"Madison Samoskevich",
		)
		val expected = arrayOf(
				"Clair DeGeorge",
				"Darya Gredzen",
				"Jessica DiGirolamo",
				"Kelly-Ann Nadeau",
				"Kate Reilly",
				"Caroline Harvey",
				"Maddy Samoskevich",
		)

		assertEquals(inputs.toSet(), PlayerNameMappings.NAME_CORRECTIONS.keys)
		for (i in inputs.indices) {
			assertEquals(expected[i], processor.processWikiName(inputs[i]))
		}
	}

	@Test
	fun processWikiName_replacesWithAccentedName() {
		val unaccentedNames = arrayOf(
				"Chloe Aurard",
				"Daniela Pejsova",
				"Elizabeth Giguère",
				"Klara Hymlarova",
				"Maja Nylen Persson",
				"Klara Peslarova",
				"Emma-Sofie Nordström",
		)
		val accentedNames = arrayOf(
				"Chloé Aurard",
				"Daniela Pejšová",
				"Élizabeth Giguère",
				"Klára Hymlárová",
				"Maja Nylén Persson",
				"Klára Peslarová",
				"Emma-Sofie Nordstrøm",
		)

		assertEquals(unaccentedNames.toSet(), PlayerNameMappings.ACCENTED_NAMES.keys)
		for (i in unaccentedNames.indices) {
			assertEquals(accentedNames[i], processor.processWikiName(unaccentedNames[i]))
		}
	}

	@Test
	fun processWikiName_returnsSameNameWhenNotInMaps() {
		val input = "Some Unknown Player"
		assertEquals(input, processor.processWikiName(input))
	}

}
