package us.mavelo.formatting

import us.mavelo.config.PlayerNameMappings

class PlayerNameProcessor {
    fun processWikiName(name: String?): String? {
        if (name == null) return null

        return name
            .let { disambiguateNames(it) }
            .let { correctWikiName(it) }
            .let { replaceAccents(it) }
    }

    private fun disambiguateNames(name: String): String {
        return if (name in PlayerNameMappings.NAMES_REQUIRING_DISAMBIGUATION) {
            "$name (ice hockey)|$name"
        } else {
            name
        }
    }

    private fun correctWikiName(name: String): String {
        return PlayerNameMappings.NAME_CORRECTIONS[name] ?: name
    }

    private fun replaceAccents(name: String): String {
        return PlayerNameMappings.ACCENTED_NAMES[name] ?: name
    }
}
