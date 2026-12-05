package us.mavelo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.fail

class AppInitializationTest {

	@Test
	fun loadDatabaseProperties_readsApplicationProperties() {
		val props = loadDatabaseProperties()
		assertEquals("jdbc:postgresql://localhost:5432/test_pwhl", props["db.url"])
		assertEquals("test_user", props["db.username"])
		assertEquals("test_password", props["db.password"])
	}

	@Test
	fun initializeDatabase_throwsWhenMigrationCannotRun() {
		val ex = assertFails { initializeDatabase() }

		// In the test classpath the org.postgresql.Driver stub does not implement java.sql.Driver, so a ClassCastException is expected
		if (ex !is ClassCastException) {
			fail($$"Expected ClassCastException but got ${ex.javaClass.name}: ${ex.message}".replace($$"${ex.javaClass.name}", ex.javaClass.name).replace($$"${ex.message}", ex.message
					?: ""))
		}

		val msg = ex.message ?: ""
		if (!msg.contains("cannot be cast to class java.sql.Driver") && !msg.contains("No suitable driver")) {
			fail($$"Unexpected exception message: $msg (type=${ex.javaClass.name})".replace($$"$msg", msg).replace($$"${ex.javaClass.name}", ex.javaClass.name))
		}
	}

	@Test
	fun displayStatsForTeams_withInvalidArgs_doesNotThrow() {
		// Pass an arg that doesn't match any team codes so the function returns early without network calls
		val args = arrayOf("ABC")
		// Should not throw
		displayStatsForTeams(args)
	}
}
