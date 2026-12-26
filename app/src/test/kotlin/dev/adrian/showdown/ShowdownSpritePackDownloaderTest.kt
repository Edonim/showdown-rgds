package dev.adrian.showdown

import org.junit.Assert.assertEquals
import org.junit.Test

class ShowdownSpritePackDownloaderTest {
    @Test
    fun mapsPokeApiIdsToShowdownSpriteIds() {
        val ids = ShowdownSpritePackDownloader.showdownIds(
            listOf(
                "bulbasaur" to 1,
                "charizard" to 6,
                "mr-mime" to 122,
                "ho-oh" to 250,
                "charizard-mega-x" to 10034,
                "mr-mime-galar" to 10168,
                "unknown-forme" to 10999
            )
        )

        assertEquals("bulbasaur", ids[1])
        assertEquals("mrmime", ids[122])
        assertEquals("hooh", ids[250])
        assertEquals("charizard-megax", ids[10034])
        assertEquals("mrmime-galar", ids[10168])
        assertEquals(null, ids[10999])
    }
}