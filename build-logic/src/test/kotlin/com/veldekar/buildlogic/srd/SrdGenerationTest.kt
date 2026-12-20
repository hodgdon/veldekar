package com.veldekar.buildlogic.srd

import com.veldekar.buildlogic.image.smallImagePath
import com.veldekar.buildlogic.writeJson
import org.intellij.lang.annotations.Language
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SrdGenerationTest {

    @Test
    fun `verify data store parsing`() {
        @Language("JSON")
        val spellsJson = """
            [
              {
                "index": "fireball",
                "veldekar": "Boom!",
                "image": "images/fireball.webp"
              }
            ]
        """

        @Language("JSON")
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
        """

        val spellsFile = File.createTempFile("spells", ".json").apply { writeJson(spellsJson); deleteOnExit() }
        val srdSpellsFile = File.createTempFile("srd-spells", ".json").apply { writeJson(srdSpellsJson); deleteOnExit() }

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
    fun `verify spell repository and route generation logic`() {
        val spell = Spell("fireball", "Boom!", "images/mushroom-cloud-preview.webp")
        val srdSpell = SrdSpell(
            index = "fireball",
            name = "Fireball",
            desc = listOf("A bright streak flashes..."),
            range = "150 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC, Component.MATERIAL),
            duration = "Instantaneous",
            concentration = false,
            castingTime = "1 action",
            level = 3
        )

        val repoSpec = SrdDataGenerator.createSpellRepositoryFileSpec(
            listOf(spell to srdSpell),
            emptyMap(),
        )
        val routesSpec = SrdDataGenerator.createSpellRoutesFileSpec(listOf(spell to srdSpell))

        assertEquals("SpellRepository", repoSpec.name)
        assertEquals("com.veldekar.data", repoSpec.packageName)

        val repoCode = repoSpec.toString()
        assertTrue(repoCode.contains("""@file:Suppress("RedundantVisibilityModifier")"""))
        assertTrue(repoCode.contains("""image = "images/mushroom-cloud-preview.webp""""))
        assertFalse(repoCode.contains("fullImage ="))
        assertFalse(repoCode.contains("ogImage ="))
        assertFalse(repoCode.contains("imageWidth ="))
        assertFalse(repoCode.contains("imageHeight ="))
        assertFalse(repoCode.contains("ogImageWidth ="))
        assertFalse(repoCode.contains("ogImageHeight ="))
        assertTrue(repoCode.contains("SpellComponent.VERBAL"))

        assertEquals("SpellRoutes", routesSpec.name)
        assertEquals("com.veldekar.pages.spells", routesSpec.packageName)
        val routesCode = routesSpec.toString()
        assertTrue(routesCode.contains("""@file:Suppress("RedundantVisibilityModifier")"""))
        assertTrue(routesCode.contains("""@Page(routeOverride = "/spell-fireball")"""))
        assertTrue(routesCode.contains("SpellDetailPage(ctx, 0)"))
    }

    @Test
    fun `verify spell without image fails codegen`() {
        val spell = Spell("bless", "Falorn blesses his allies.", image = null)
        val srdSpell = SrdSpell(
            index = "bless",
            name = "Bless",
            desc = listOf("You bless up to three creatures..."),
            range = "30 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC, Component.MATERIAL),
            duration = "Concentration, up to 1 minute",
            concentration = true,
            castingTime = "1 action",
            level = 1
        )

        val error = assertFailsWith<IllegalStateException> {
            SrdDataGenerator.createSpellRepositoryFileSpec(
                listOf(spell to srdSpell),
                emptyMap(),
            )
        }
        assertTrue(error.message.orEmpty().contains("bless"))
    }

    @Test
    fun `verify damage parsing as array and object`() {
        @Language("JSON")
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
        """

        @Language("JSON")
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
        """

        val arrayFile = File.createTempFile("array-damage", ".json").apply { writeJson(arrayDamageJson); deleteOnExit() }
        val objectFile = File.createTempFile("object-damage", ".json").apply { writeJson(objectDamageJson); deleteOnExit() }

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

        val meta = SrdDataGenerator.computeMetadata(iceStorm, emptyMap())
        assertEquals("Bludgeoning 2d8 + Cold 4d6", meta.damageBase)
        assertEquals(listOf("4" to "2d8 + 4d6", "5" to "3d8 + 4d6"), meta.damageScaling)
    }

    @Test
    fun `verify healing spell with MOD parses and labels as Healing`() {
        @Language("JSON")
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
        """

        val file = File.createTempFile("mass-cure-wounds", ".json").apply { writeJson(massCureWoundsJson); deleteOnExit() }
        val spells = SrdJsonReader.loadSrdSpells(file)
        val spell = spells.getValue("mass-cure-wounds")

        val meta = SrdDataGenerator.computeMetadata(spell, emptyMap())
        assertEquals("3d8 + MOD", meta.damageBase)
        assertEquals("Healing", meta.damageLabel)
        assertTrue(("5" to "3d8 + MOD") in meta.damageScaling)
        assertTrue(("7" to "5d8 + MOD") in meta.damageScaling)
    }

    @Test
    fun `verify multi-damage spell with OR scaling parses and parenthesizes`() {
        @Language("JSON")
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
        """

        val file = File.createTempFile("flame-strike", ".json").apply { writeJson(flameStrikeJson); deleteOnExit() }
        val spells = SrdJsonReader.loadSrdSpells(file)
        val spell = spells.getValue("flame-strike")

        val meta = SrdDataGenerator.computeMetadata(spell, emptyMap())
        assertEquals("Fire 4d6 + Radiant 4d6", meta.damageBase)
        assertEquals("Damage", meta.damageLabel)
        assertTrue(("5" to "4d6 + 4d6") in meta.damageScaling)
        assertTrue(("6" to "(4d6 OR 5d6) + (4d6 OR 5d6)") in meta.damageScaling)
        assertTrue(("7" to "(4d6 OR 6d6) + (4d6 OR 6d6)") in meta.damageScaling)
    }

    @Test
    fun `verify spells-ai fallback merges missing images and preserves hand-drawn images`() {
        @Language("JSON")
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
        """

        @Language("JSON")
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
        """

        val spellsFile = File.createTempFile("spells", ".json").apply { writeJson(spellsJson); deleteOnExit() }
        val spellsAiFile = File.createTempFile("spells-ai", ".json").apply { writeJson(spellsAiJson); deleteOnExit() }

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
    fun `verify smallSpellImagePath, additionalImages, and isAiImage propagation`() {
        assertEquals("", smallImagePath(""))
        assertEquals("ai/bless-small.webp", smallImagePath("ai/bless.webp"))
        assertEquals("images/mushroom-cloud-preview-small.webp", smallImagePath("images/mushroom-cloud-preview.webp"))

        val aiSpell = Spell("bless", "Falorn blesses his allies.", image = "ai/bless.webp", isAiImage = true)
        val handSpell = Spell(
            index = "fireball",
            veldekar = "Boom!",
            image = "images/mushroom-cloud-preview.webp",
            additionalImages = listOf(
                SpellLabeledImage(label = "Taller Image", image = "images/mushroom-cloud.webp")
            ),
            isAiImage = false,
        )
        val blessSrd = SrdSpell(
            index = "bless",
            name = "Bless",
            desc = listOf("You bless up to three creatures..."),
            range = "30 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC, Component.MATERIAL),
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
            duration = "Instantaneous",
            concentration = false,
            castingTime = "1 action",
            level = 3
        )

        val repoCode = SrdDataGenerator.createSpellRepositoryFileSpec(
            listOf(aiSpell to blessSrd, handSpell to fireballSrd),
            emptyMap(),
        ).toString()

        assertTrue(repoCode.contains("""image = "ai/bless.webp""""))
        assertTrue(repoCode.contains("isAiImage = true"))
        assertTrue(repoCode.contains("""image = "images/mushroom-cloud-preview.webp""""))
        assertTrue(repoCode.contains("""SpellImageLink(label = "Taller Image", url = "images/mushroom-cloud.webp")"""))
        assertFalse(repoCode.contains("fullImage ="))
        assertFalse(repoCode.contains("ogImage ="))
        assertFalse(repoCode.contains("imageWidth ="))
        assertFalse(repoCode.contains("imageHeight ="))
        assertFalse(repoCode.contains("ogImageWidth ="))
        assertFalse(repoCode.contains("ogImageHeight ="))
    }

    @Test
    fun `verify DcSuccess and AreaOfEffectType display text and metadata formatting`() {
        assertEquals("None", DcSuccess.NONE.displayText())
        assertEquals("Half", DcSuccess.HALF.displayText())
        assertEquals("Other", DcSuccess.OTHER.displayText())

        assertEquals("Cone", AreaOfEffectType.CONE.displayText())
        assertEquals("Cube", AreaOfEffectType.CUBE.displayText())
        assertEquals("Cylinder", AreaOfEffectType.CYLINDER.displayText())
        assertEquals("Line", AreaOfEffectType.LINE.displayText())
        assertEquals("Sphere", AreaOfEffectType.SPHERE.displayText())

        val fireball = SrdSpell(
            index = "fireball",
            name = "Fireball",
            desc = listOf("A bright streak flashes..."),
            range = "150 feet",
            components = listOf(Component.VERBAL, Component.SOMATIC, Component.MATERIAL),
            duration = "Instantaneous",
            concentration = false,
            castingTime = "1 action",
            level = 3,
            dc = SrdDc(
                dcType = SrdReference("dex", "DEX"),
                dcSuccess = DcSuccess.HALF,
            ),
            areaOfEffect = SrdAreaOfEffect(
                type = AreaOfEffectType.SPHERE,
                size = 20,
            ),
        )

        val meta = SrdDataGenerator.computeMetadata(
            fireball,
            mapOf("dex" to AbilityScore(index = "dex", name = "Dexterity")),
        )
        assertEquals("Dexterity (Half)", meta.savingThrow)
        assertEquals("20-ft Sphere", meta.aoe)
    }
}
