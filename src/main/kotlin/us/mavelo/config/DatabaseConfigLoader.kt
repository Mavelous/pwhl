package us.mavelo.config

import java.util.Properties

class DatabaseConfigLoader {
    fun loadDatabaseProperties(): Map<String, String> {
        val properties = Properties()
        val configStream = DatabaseConfigLoader::class.java.classLoader
            .getResourceAsStream("application.properties")
            ?: throw IllegalStateException("application.properties not found in classpath")

        return configStream.use {
            properties.load(it)
            properties.toMap()
                .mapKeys { it.key.toString() }
                .mapValues { it.value.toString() }
        }
    }

    fun validateRequiredProperties(config: Map<String, String>): ValidatedConfig {
        return ValidatedConfig(
            url = config["db.url"] ?: throw IllegalStateException("db.url not configured in application.properties"),
            username = config["db.username"] ?: throw IllegalStateException("db.username not configured in application.properties"),
            password = config["db.password"] ?: ""
        )
    }
}

data class ValidatedConfig(
    val url: String,
    val username: String,
    val password: String
)
