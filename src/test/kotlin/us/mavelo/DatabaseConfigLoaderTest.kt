package us.mavelo

import us.mavelo.config.DatabaseConfigLoader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

class DatabaseConfigLoaderTest {

    @Test
    fun loadDatabaseProperties_readsApplicationProperties() {
        val loader = DatabaseConfigLoader()
        val props = loader.loadDatabaseProperties()

        assertEquals("jdbc:postgresql://localhost:5432/test_pwhl", props["db.url"])
        assertEquals("test_user", props["db.username"])
        assertEquals("test_password", props["db.password"])
    }

    @Test
    fun validateRequiredProperties_returnsValidatedConfig() {
        val loader = DatabaseConfigLoader()
        val config = loader.loadDatabaseProperties()
        val validated = loader.validateRequiredProperties(config)

        assertEquals("jdbc:postgresql://localhost:5432/test_pwhl", validated.url)
        assertEquals("test_user", validated.username)
        assertEquals("test_password", validated.password)
    }

    @Test
    fun validateRequiredProperties_defaultsPasswordToEmptyStringWhenMissing() {
        val loader = DatabaseConfigLoader()
        val validated = loader.validateRequiredProperties(
            mapOf(
                "db.url" to "jdbc:postgresql://localhost:5432/test_pwhl",
                "db.username" to "test_user"
            )
        )

        assertEquals("", validated.password)
    }

    @Test
    fun validateRequiredProperties_throwsWhenUsernameMissing() {
        val loader = DatabaseConfigLoader()
        val ex = assertFails {
            loader.validateRequiredProperties(mapOf("db.url" to "jdbc:postgresql://localhost:5432/test_pwhl"))
        }

        assertEquals("db.username not configured in application.properties", ex.message)
    }
}
