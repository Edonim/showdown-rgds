package dev.adrian.showdown

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ShowdownSpritePackTest {
    @get:Rule
    val temp = TemporaryFolder()

    @After
    fun resetPackState() {
        ShowdownSpritePack.selectRoot(emptyList())
    }

    @Test
    fun findsAPackOnAnySdCardAndResolvesShowdownStylePaths() {
        val sdCard = temp.newFolder("sd")
        val animated = File(sdCard, "${ShowdownSpritePack.FOLDER_NAME}/sprites/ani").apply { mkdirs() }
        File(animated, "garchomp.gif").writeBytes(byteArrayOf(1, 2, 3))

        val root = ShowdownSpritePack.selectRoot(
            ShowdownSpritePack.candidateRoots(listOf(temp.newFolder("internal"), sdCard), emptyList())
        )

        assertNotNull(root)
        assertNotNull(ShowdownSpritePack.resolve("sprites/ani/garchomp.gif"))
        assertNull(ShowdownSpritePack.resolve("sprites/ani/missing.gif"))
        assertNull(ShowdownSpritePack.resolve("sprites/ani/../../secret.gif"))
        assertNull(ShowdownSpritePack.resolve("https://example.com/sprites/ani/garchomp.gif"))
    }

    @Test
    fun withoutAPackNothingIsResolvedAndTheMenuSaysOnline() {
        ShowdownSpritePack.selectRoot(listOf(temp.newFolder("empty")))

        assertNull(ShowdownSpritePack.root)
        assertNull(ShowdownSpritePack.resolve("sprites/ani/garchomp.gif"))
        assertEquals(" (online)", ShowdownSpritePack.styleLabelSuffix(BattleSession.SpriteStyle.CLASSIC_2D))
        assertEquals("", ShowdownSpritePack.styleLabelSuffix(BattleSession.SpriteStyle.MODERN_3D))
    }

    @Test
    fun derivesTheVolumeRootFromAnAppSpecificDirectory() {
        val root = ShowdownSpritePack.volumeRootOf(File("/storage/ABCD-1234/Android/data/dev.adrian.showdown/files"))

        assertEquals(File("/storage/ABCD-1234"), root)
        assertNull(ShowdownSpritePack.volumeRootOf(File("/data/user/0/dev.adrian.showdown/files")))
    }

    @Test
    fun classicSpritesUseShowdownFormeIds() {
        assertEquals(listOf("charizard-megax", "charizardmegax"), ShowdownAssetPaths.showdownSpriteIds("Charizard-Mega-X"))
        assertEquals(listOf("hooh"), ShowdownAssetPaths.showdownSpriteIds("Ho-Oh"))
        assertEquals(listOf("mrmime-galar", "mrmimegalar"), ShowdownAssetPaths.showdownSpriteIds("Mr. Mime-Galar"))
        assertEquals(listOf("garchomp"), ShowdownAssetPaths.showdownSpriteIds("Garchomp"))
    }

    @Test
    fun classicSpriteCandidatesPointAtTheAniCollectionOnly() {
        val request = BattleSpriteRequest.forPlayer("Landorus-Therian", BattleSession.SpriteStyle.CLASSIC_2D, shiny = true)
        val candidates = ShowdownAssetPaths.battleSpriteCandidates(request)

        assertTrue(candidates.first() == "sprites/ani-back-shiny/landorus-therian.gif")
        assertTrue(candidates.all { it.startsWith("sprites/ani-back-shiny/") })
        assertFalse(candidates.any { it.startsWith("http") })
    }
}
