package us.mavelo.config

object PlayerNameMappings {
	val NAMES_REQUIRING_DISAMBIGUATION = setOf(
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

	val NAME_CORRECTIONS = mapOf(
			"Clair Degeorge" to "Clair DeGeorge",
			"Daria Gredzen" to "Darya Gredzen",
			"Jessica Digirolamo" to "Jessica DiGirolamo",
			"Kelly Ann Nadeau" to "Kelly-Ann Nadeau",
			"Kathryn Reilly" to "Kate Reilly",
			"KK Harvey" to "Caroline Harvey",
			"Madison Samoskevich" to "Maddy Samoskevich",
	)

	val ACCENTED_NAMES = mapOf(
			"Chloe Aurard" to "Chloé Aurard",
			"Daniela Pejsova" to "Daniela Pejšová",
			"Elizabeth Giguère" to "Élizabeth Giguère",
			"Klara Hymlarova" to "Klára Hymlárová",
			"Maja Nylen Persson" to "Maja Nylén Persson",
			"Klara Peslarova" to "Klára Peslarová",
			"Emma-Sofie Nordström" to "Emma-Sofie Nordstrøm",
	)
}
