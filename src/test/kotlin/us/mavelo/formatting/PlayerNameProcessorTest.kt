package us.mavelo.formatting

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
            "Hannah Miller",
            "Kateřina Mrázová",
            "Lucy Morgan",
            "Maggie Flaherty",
            "Maureen Murphy",
            "Sammy Davis",
            "Taylor Baker",
            "Taylor House",
        )

        for (name in dabNames) {
            val expected = "$name (ice hockey)|$name"
            assertEquals(expected, processor.processWikiName(name))
        }
    }

    @Test
    fun processWikiName_returnsCorrectWikiName() {
        val inputs = arrayOf(
            "Clair Degeorge",
            "Jessica Digirolamo",
            "Kelly Ann Nadeau",
            "Kathryn Reilly",
            "Madison Samoskevich",
        )
        val expected = arrayOf(
            "Clair DeGeorge",
            "Jessica DiGirolamo",
            "Kelly-Ann Nadeau",
            "Kate Reilly",
            "Maddy Samoskevich",
        )

        for (i in inputs.indices) {
            assertEquals(expected[i], processor.processWikiName(inputs[i]))
        }
    }

    @Test
    fun processWikiName_replacesWithAccentedName() {
        val unaccentedNames = arrayOf(
            "Chloe Aurard",
            "Clair Degeorge",
            "Daniela Pejsova",
            "Elizabeth Giguère",
            "Jessica Digirolamo",
            "Klara Hymlarova",
            "Kelly Ann Nadeau",
            "Maja Nylen Persson",
            "Klara Peslarova",
        )
        val accentedNames = arrayOf(
            "Chloé Aurard",
            "Clair DeGeorge",
            "Daniela Pejšová",
            "Élizabeth Giguère",
            "Jessica DiGirolamo",
            "Klára Hymlárová",
            "Kelly-Ann Nadeau",
            "Maja Nylén Persson",
            "Klára Peslarová",
        )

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
