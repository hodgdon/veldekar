package com.veldekar.buildlogic.srd

import com.veldekar.buildlogic.image.ImageDimension
import com.veldekar.buildlogic.image.smallImagePath
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SrdGenerationTest {

    @Test
    fun `verify data store parsing`() {
        val spellsJson = """
            [
              {
                "index": "fireball",
                "veldekar": "Boom!",
                "image": "images/fireball.webp"
              }
            ]
        """.trimIndent()

        val srdSpellsJson = """
            [
              {
                "index": "fireball",
                "name": "Fireball",
                "desc": ["A bright streak flashes..."],
                "higher_level": ["The damage increases by 1d6..."],
                "range": "150 feet",
                "components": ["V", "S", "M"],
                "material": "A tiny ball of bat guano and sulfur.",
                "ritual": false,
                "duration": "Instantaneous",
                "concentration": false,
                "casting_time": "1 action",
                "level": 3
              }
            ]
        """.trimIndent()

        val spellsFile = File.createTempFile("spells", ".json").apply { writeText(spellsJson); deleteOnExit() }
        val srdSpellsFile = File.createTempFile("srd-spells", ".json").apply { writeText(srdSpellsJson); deleteOnExit() }

        val spells = SrdJsonReader.loadSpells(spellsFile)
        val srdSpells = SrdJsonReader.loadSrdSpells(srdSpellsFile)

        assertEquals(1, spells.size)
        assertEquals("fireball", spells[0].index)
        assertEquals("Boom!", spells[0].veldekar)

        assertTrue(srdSpells.containsKey("fireball"))
        assertEquals("Fireball", srdSpells["fireball"]?.name)
        assertEquals(3, srdSpells["fireball"]?.level)
    }

    @Test
    fun `verify markdown generation`() {
        val srdSpell = SrdSpell(
            index = "fireball",
            name = "Fireball",
            desc = listOf("A bright streak flashes..."),
            higherLevel = listOf("The damage increases by 1d6..."),
            range = "150 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC, Component.MATERIAL),
            ritual = false,
            duration = "Instantaneous",
            concentration = false,
            castingTime = "1 action",
            level = 3
        )

        val markdown = SrdMarkdownGenerator.generateSpellMarkdown(srdSpell)

        assertTrue(markdown.contains("A bright streak flashes..."))
        assertTrue(markdown.contains("**At Higher Levels.** "))
        assertTrue(markdown.contains("The damage increases by 1d6..."))
    }

    @Test
    fun `normalizes SRD markdown headings to start at h2`() {
        val srdSpell = SrdSpell(
            index = "animate-objects",
            name = "Animate Objects",
            desc = listOf(
                "Objects come to life at your command.",
                "##### Animated Object Statistics",
                "###### Subtable Note",
                "| Size | HP |",
                "|---|---|",
                "| Tiny | 20 |"
            ),
            range = "120 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC),
            ritual = false,
            duration = "Concentration, up to 1 minute",
            concentration = true,
            castingTime = "1 action",
            level = 5
        )

        val markdown = SrdMarkdownGenerator.generateSpellMarkdown(srdSpell)

        assertTrue(markdown.contains("## Animated Object Statistics"))
        assertTrue(markdown.contains("### Subtable Note"))
        assertFalse(markdown.contains("##### Animated Object Statistics"))
    }

    @Test
    fun `verify composable generation logic`() {
        val spell = Spell("fireball", "Boom!", "images/fireball.png")
        val srdSpell = SrdSpell(
            index = "fireball",
            name = "Fireball",
            desc = listOf("A bright streak flashes..."),
            range = "150 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC, Component.MATERIAL),
            ritual = false,
            duration = "Instantaneous",
            concentration = false,
            castingTime = "1 action",
            level = 3
        )

        val imageDimensions = mapOf("images/fireball.png" to ImageDimension(400, 300))
        val pageSpec = SrdComposableGenerator.createSpellPageSpec(spell, srdSpell, imageDimensions)
        val listSpec = SrdComposableGenerator.createSpellsListPageSpec(listOf(spell), mapOf("fireball" to srdSpell))

        assertEquals("FireballPage", pageSpec.name)
        assertEquals("com.veldekar.pages.spells", pageSpec.packageName)

        val code = pageSpec.toString()
        assertTrue(code.contains("ogImageWidth = 400"))
        assertTrue(code.contains("ogImageHeight = 300"))

        assertEquals("SpellsPage", listSpec.name)
        assertEquals("com.veldekar.pages", listSpec.packageName)
    }

    @Test
    fun `verify spell without image omits ogImage`() {
        val spell = Spell("bless", "Falorn blesses his allies.", image = null)
        val srdSpell = SrdSpell(
            index = "bless",
            name = "Bless",
            desc = listOf("You bless up to three creatures..."),
            range = "30 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC, Component.MATERIAL),
            ritual = false,
            duration = "Concentration, up to 1 minute",
            concentration = true,
            castingTime = "1 action",
            level = 1
        )

        val pageSpec = SrdComposableGenerator.createSpellPageSpec(spell, srdSpell)
        val code = pageSpec.toString()
        assertFalse(code.contains("ogImage ="))
        assertFalse(code.contains("ogImageAlt ="))
        assertFalse(code.contains("fullImage ="))
    }

    @Test
    fun `verify damage parsing as array and object`() {
        val arrayDamageJson = """
            [
              {
                "index": "fireball",
                "name": "Fireball",
                "desc": ["A bright streak flashes..."],
                "range": "150 feet",
                "components": ["V", "S", "M"],
                "ritual": false,
                "duration": "Instantaneous",
                "concentration": false,
                "casting_time": "1 action",
                "level": 3,
                "damage": [
                  {
                    "damage_type": { "index": "fire", "name": "Fire" },
                    "damage_at_slot_level": { "3": "8d6", "4": "9d6" }
                  }
                ]
              }
            ]
        """.trimIndent()

        val objectDamageJson = """
            [
              {
                "index": "fireball",
                "name": "Fireball",
                "desc": ["A bright streak flashes..."],
                "range": "150 feet",
                "components": ["V", "S", "M"],
                "ritual": false,
                "duration": "Instantaneous",
                "concentration": false,
                "casting_time": "1 action",
                "level": 3,
                "damage": {
                  "damage_type": { "index": "fire", "name": "Fire" },
                  "damage_at_slot_level": { "3": "8d6", "4": "9d6" }
                }
              }
            ]
        """.trimIndent()

        val arrayFile = File.createTempFile("array-damage", ".json").apply { writeText(arrayDamageJson); deleteOnExit() }
        val objectFile = File.createTempFile("object-damage", ".json").apply { writeText(objectDamageJson); deleteOnExit() }

        val arraySpells = SrdJsonReader.loadSrdSpells(arrayFile)
        val objectSpells = SrdJsonReader.loadSrdSpells(objectFile)

        assertEquals(1, arraySpells["fireball"]?.damage?.size)
        assertEquals("Fire", arraySpells["fireball"]?.damage?.first()?.damageType?.name)
        assertEquals(1, objectSpells["fireball"]?.damage?.size)
        assertEquals("Fire", objectSpells["fireball"]?.damage?.first()?.damageType?.name)
    }

    @Test
    fun `verify composable generation with multi-type damage`() {
        val iceStorm = SrdSpell(
            index = "ice-storm",
            name = "Ice Storm",
            desc = listOf("A hail of rock-hard ice pounds to the ground..."),
            range = "300 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC, Component.MATERIAL),
            material = "A pinch of dust and a few drops of water.",
            ritual = false,
            duration = "Instantaneous",
            concentration = false,
            castingTime = "1 action",
            level = 4,
            damage = listOf(
                SrdDamage(
                    damageType = SrdReference("bludgeoning", "Bludgeoning"),
                    damageAtSlotLevel = mapOf(
                        "4" to DiceRoll(listOf(DiceRollPart(2, 8))),
                        "5" to DiceRoll(listOf(DiceRollPart(3, 8)))
                    )
                ),
                SrdDamage(
                    damageType = SrdReference("cold", "Cold"),
                    damageAtSlotLevel = mapOf(
                        "4" to DiceRoll(listOf(DiceRollPart(4, 6))),
                        "5" to DiceRoll(listOf(DiceRollPart(4, 6)))
                    )
                )
            )
        )

        val metadataSpec = SrdComposableGenerator.createSpellMetadataSpec(iceStorm, emptyMap())
        val code = metadataSpec.toString()
        assertTrue(code.contains("""damageBase = "Bludgeoning 2d8 + Cold 4d6""""))
        assertTrue(code.contains(""""4" to "2d8 + 4d6""""))
        assertTrue(code.contains(""""5" to "3d8 + 4d6""""))
    }

    @Test
    fun `verify healing spell with MOD parses and labels as Healing`() {
        val massCureWoundsJson = """
            [
              {
                "index": "mass-cure-wounds",
                "name": "Mass Cure Wounds",
                "desc": ["A wave of healing energy washes out from a point of your choice within range."],
                "range": "60 feet",
                "components": ["V", "S"],
                "ritual": false,
                "duration": "Instantaneous",
                "concentration": false,
                "casting_time": "1 action",
                "level": 5,
                "heal_at_slot_level": {
                  "5": "3d8 + MOD",
                  "6": "4d8 + MOD",
                  "7": "5d8 + MOD",
                  "8": "6d8 + MOD",
                  "9": "7d8 + MOD"
                }
              }
            ]
        """.trimIndent()

        val file = File.createTempFile("mass-cure-wounds", ".json").apply { writeText(massCureWoundsJson); deleteOnExit() }
        val spells = SrdJsonReader.loadSrdSpells(file)
        val spell = spells.getValue("mass-cure-wounds")

        val metadataSpec = SrdComposableGenerator.createSpellMetadataSpec(spell, emptyMap())
        val code = metadataSpec.toString()
        assertTrue(code.contains("""damageBase = "3d8 + MOD""""))
        assertTrue(code.contains("""damageLabel = "Healing""""))
        assertTrue(code.contains(""""5" to "3d8 + MOD""""))
        assertTrue(code.contains(""""7" to "5d8 + MOD""""))
    }

    @Test
    fun `verify multi-damage spell with OR scaling parses and parenthesizes`() {
        val flameStrikeJson = """
            [
              {
                "index": "flame-strike",
                "name": "Flame Strike",
                "desc": ["A vertical column of divine fire roars down from the heavens in a location you specify."],
                "range": "60 feet",
                "components": ["V", "S", "M"],
                "material": "Pinch of sulfur.",
                "ritual": false,
                "duration": "Instantaneous",
                "concentration": false,
                "casting_time": "1 action",
                "level": 5,
                "damage": [
                  {
                    "damage_type": { "index": "fire", "name": "Fire" },
                    "damage_at_slot_level": {
                      "5": "4d6",
                      "6": "4d6 OR 5d6",
                      "7": "4d6 OR 6d6"
                    }
                  },
                  {
                    "damage_type": { "index": "radiant", "name": "Radiant" },
                    "damage_at_slot_level": {
                      "5": "4d6",
                      "6": "4d6 OR 5d6",
                      "7": "4d6 OR 6d6"
                    }
                  }
                ]
              }
            ]
        """.trimIndent()

        val file = File.createTempFile("flame-strike", ".json").apply { writeText(flameStrikeJson); deleteOnExit() }
        val spells = SrdJsonReader.loadSrdSpells(file)
        val spell = spells.getValue("flame-strike")

        val metadataSpec = SrdComposableGenerator.createSpellMetadataSpec(spell, emptyMap())
        val code = metadataSpec.toString()
        assertTrue(code.contains("""damageBase = "Fire 4d6 + Radiant 4d6""""))
        assertTrue(code.contains(""""5" to "4d6 + 4d6""""))
        assertTrue(code.contains(""""6" to "(4d6 OR 5d6) + (4d6 OR 5d6)""""))
        assertTrue(code.contains(""""7" to "(4d6 OR 6d6) + (4d6 OR 6d6)""""))
        assertFalse(code.contains("damageLabel ="))
    }

    @Test
    fun `verify spells-ai fallback merges missing images and preserves hand-drawn images`() {
        val spellsJson = """
            [
              {
                "index": "fireball",
                "veldekar": "Hand-drawn",
                "image": "images/mushroom-cloud.webp"
              },
              {
                "index": "bless",
                "veldekar": "AI fallback",
                "image": null
              },
              {
                "index": "awaken",
                "veldekar": "No image yet",
                "image": null
              }
            ]
        """.trimIndent()

        val spellsAiJson = """
            [
              {
                "index": "fireball",
                "image": "ai/fireball.webp"
              },
              {
                "index": "bless",
                "image": "ai/bless.webp"
              }
            ]
        """.trimIndent()

        val spellsFile = File.createTempFile("spells", ".json").apply { writeText(spellsJson); deleteOnExit() }
        val spellsAiFile = File.createTempFile("spells-ai", ".json").apply { writeText(spellsAiJson); deleteOnExit() }

        val merged = SrdJsonReader.loadSpells(spellsFile, spellsAiFile)
        assertEquals(3, merged.size)

        val fireball = merged[0]
        assertEquals("images/mushroom-cloud.webp", fireball.image)
        assertFalse(fireball.isAiImage)

        val bless = merged[1]
        assertEquals("ai/bless.webp", bless.image)
        assertTrue(bless.isAiImage)

        val awaken = merged[2]
        assertNull(awaken.image)
        assertFalse(awaken.isAiImage)
    }

    @Test
    fun `verify smallSpellImagePath, small display image, ogImage preservation, and isAiImage propagation`() {
        assertEquals("", smallImagePath(""))
        assertEquals("ai/bless-small.webp", smallImagePath("ai/bless.webp"))
        assertEquals("images/mushroom-cloud-small.webp", smallImagePath("images/mushroom-cloud.webp"))

        val aiSpell = Spell("bless", "Falorn blesses his allies.", image = "ai/bless.webp", isAiImage = true)
        val handSpell = Spell("fireball", "Boom!", image = "images/mushroom-cloud.webp", isAiImage = false)
        val blessSrd = SrdSpell(
            index = "bless",
            name = "Bless",
            desc = listOf("You bless up to three creatures..."),
            range = "30 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC, Component.MATERIAL),
            ritual = false,
            duration = "Concentration, up to 1 minute",
            concentration = true,
            castingTime = "1 action",
            level = 1
        )
        val fireballSrd = SrdSpell(
            index = "fireball",
            name = "Fireball",
            desc = listOf("A bright streak flashes..."),
            range = "150 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC, Component.MATERIAL),
            ritual = false,
            duration = "Instantaneous",
            concentration = false,
            castingTime = "1 action",
            level = 3
        )

        val dimensions = mapOf(
            "ai/bless.webp" to ImageDimension(1200, 630),
            "ai/bless-small.webp" to ImageDimension(520, 273),
            "images/mushroom-cloud.webp" to ImageDimension(1315, 1068),
            "images/mushroom-cloud-small.webp" to ImageDimension(520, 422)
        )

        val blessPageCode = SrdComposableGenerator.createSpellPageSpec(aiSpell, blessSrd, dimensions).toString()
        assertTrue(blessPageCode.contains("""ogImage = "ai/bless.webp""""))
        assertTrue(blessPageCode.contains("ogImageWidth = 1_200") || blessPageCode.contains("ogImageWidth = 1200"))
        assertTrue(blessPageCode.contains("ogImageHeight = 630"))
        assertTrue(blessPageCode.contains("""image = "ai/bless-small.webp""""))
        assertTrue(blessPageCode.contains("""fullImage = "ai/bless.webp""""))
        assertTrue(blessPageCode.contains("imageWidth = 520"))
        assertTrue(blessPageCode.contains("imageHeight = 273"))
        assertTrue(blessPageCode.contains("isAiImage = true"))
        assertTrue(blessPageCode.contains("""path = "/spells#bless""""))
        assertTrue(blessPageCode.contains("UndecoratedLinkVariant.then(UncoloredLinkVariant)"))
        assertTrue(blessPageCode.contains("""ariaLabel("Close and return to spells list")"""))

        val fireballPageCode = SrdComposableGenerator.createSpellPageSpec(handSpell, fireballSrd, dimensions).toString()
        assertTrue(fireballPageCode.contains("""ogImage = "images/mushroom-cloud.webp""""))
        assertTrue(fireballPageCode.contains("""image = "images/mushroom-cloud-small.webp""""))
        assertTrue(fireballPageCode.contains("""fullImage = "images/mushroom-cloud.webp""""))
        assertFalse(fireballPageCode.contains("isAiImage = true"))
        assertTrue(fireballPageCode.contains("""path = "/spells#fireball""""))

        val listCode = SrdComposableGenerator.createSpellsListPageSpec(
            listOf(aiSpell, handSpell),
            mapOf("bless" to blessSrd, "fireball" to fireballSrd),
            dimensions
        ).toString()
        assertTrue(listCode.contains("""image = "ai/bless-small.webp""""))
        assertTrue(listCode.contains("""image = "images/mushroom-cloud-small.webp""""))
        assertTrue(listCode.contains("""ImageMenuItem(label = "Full Sized Image", url = "ai/bless.webp")"""))
        assertTrue(listCode.contains("""ImageMenuItem(label = "Full Sized Image", url = "images/mushroom-cloud.webp")"""))
        assertTrue(listCode.contains("ImageContextMenuState("))
        assertTrue(listCode.contains(", trigger)"))
        assertTrue(listCode.contains("ImageContextMenu(state = menuState, onClose = { contextMenuState = null })"))
        assertTrue(listCode.contains("isAiImage = true"))
        assertTrue(listCode.contains("import com.veldekar.components.srd.SpellItem"))
        assertTrue(listCode.contains("DisposableEffect(ctx.route.fragment)"))
        assertTrue(listCode.contains("scrollIntoView"))

        val sharedCode = SrdComposableGenerator.generateSharedComponentsSpec().toString()
        assertTrue(sharedCode.contains("SpellHeaderContainerStyle"))
        assertTrue(sharedCode.contains("SpellImageStyle"))
        assertTrue(sharedCode.contains("SpellImageElementStyle"))
        assertTrue(sharedCode.contains("SpellMetadataCardStyle"))
        assertTrue(sharedCode.contains("SpellPopupCardStyle"))
        assertTrue(sharedCode.contains("SpellItemCardStyle"))
        assertTrue(sharedCode.contains("SpellItemCardStyle.toModifier().id(index)"))
        assertTrue(sharedCode.contains("""property("scroll-margin-top", "1rem")"""))
        assertFalse(sharedCode.contains("ColorMode.current"))
        assertTrue(sharedCode.contains("18.9.cssRem"))
        assertTrue(sharedCode.contains("10.cssRem"))
        assertTrue(sharedCode.contains("2.4.cssRem"))
        assertTrue(sharedCode.contains("LazyImg("))
        assertTrue(sharedCode.contains("ImageContextMenuTarget("))
        assertTrue(sharedCode.contains("ImageContextMenuTrigger"))
        assertTrue(sharedCode.contains("ImageContextMenu(state = menuState, onClose = { contextMenuState = null })"))
        assertTrue(sharedCode.contains("\"✨\""))
    }
}
