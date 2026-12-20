package com.veldekar.buildlogic.srd

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonTransformingSerializer

@Serializable
data class SpellLabeledImage(
    @SerialName("label") val label: String,
    @SerialName("image") val image: String,
)

@Serializable
data class Spell(
    @SerialName("index") val index: String,
    @SerialName("veldekar") val veldekar: String,
    @SerialName("image") val image: String? = null,
    @SerialName("additionalImages") val additionalImages: List<SpellLabeledImage> = emptyList(),
    val isAiImage: Boolean = false
)

@Serializable
data class SpellAiEntry(
    @SerialName("index") val index: String,
    @SerialName("image") val image: String? = null
)

@Serializable
enum class Component {
    @SerialName("V")
    VERBAL,

    @SerialName("S")
    SOMATIC,

    @SerialName("M")
    MATERIAL
}

@Serializable
enum class DcSuccess {
    @SerialName("none")
    NONE,

    @SerialName("half")
    HALF,

    @SerialName("other")
    OTHER;

    fun displayText(): String = when (this) {
        NONE -> "None"
        HALF -> "Half"
        OTHER -> "Other"
    }
}

@Serializable
data class SrdDc(
    @SerialName("dc_type") val dcType: SrdReference,
    @SerialName("dc_success") val dcSuccess: DcSuccess,
)

@Serializable
data class AbilityScore(
    @SerialName("index") val index: String,
    @SerialName("name") val name: String,
)

@Serializable
data class DiceRollPart(
    val numDice: Int = 0,
    val dieType: Int = 0,
    val modifier: Int = 0,
    val text: String? = null
) {
    fun format(): String = when {
        text != null -> text
        numDice > 0 && dieType > 0 -> {
            if (modifier > 0) "${numDice}d$dieType + $modifier"
            else "${numDice}d$dieType"
        }
        else -> modifier.toString()
    }
}

@Serializable(with = DiceRollSerializer::class)
data class DiceRoll(val parts: List<DiceRollPart> = emptyList()) {
    fun format(): String = parts.joinToString(" + ") { it.format() }
}

object DiceRollSerializer : KSerializer<DiceRoll> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("DiceRoll", PrimitiveKind.STRING)

    private val rollRegex = Regex("""^(\d+)d(\d+)(?:\s*\+\s*(\d+))?$""")
    private val flatRegex = Regex("""^(\d+)$""")

    override fun deserialize(decoder: Decoder): DiceRoll {
        val string = decoder.decodeString()
        val parts = string.split(Regex("""\s*\+\s*""")).mapNotNull { rawPart ->
            val part = rawPart.trim()
            if (part.isEmpty()) return@mapNotNull null
            rollRegex.matchEntire(part)?.let { match ->
                val numDice = match.groupValues[1].toInt()
                val dieType = match.groupValues[2].toInt()
                val modifier = match.groupValues[3].takeIf { it.isNotEmpty() }?.toInt() ?: 0
                DiceRollPart(numDice, dieType, modifier)
            } ?: flatRegex.matchEntire(part)?.let { match ->
                val modifier = match.groupValues[1].toInt()
                DiceRollPart(modifier = modifier)
            } ?: DiceRollPart(text = part)
        }
        return DiceRoll(parts)
    }

    override fun serialize(encoder: Encoder, value: DiceRoll) {
        encoder.encodeString(value.format())
    }
}

@Serializable
enum class AreaOfEffectType {
    @SerialName("cone")
    CONE,

    @SerialName("cube")
    CUBE,

    @SerialName("cylinder")
    CYLINDER,

    @SerialName("line")
    LINE,

    @SerialName("sphere")
    SPHERE;

    fun displayText(): String = when (this) {
        CONE -> "Cone"
        CUBE -> "Cube"
        CYLINDER -> "Cylinder"
        LINE -> "Line"
        SPHERE -> "Sphere"
    }
}

@Serializable
data class SrdAreaOfEffect(
    @SerialName("type") val type: AreaOfEffectType,
    @SerialName("size") val size: Int,
)

@Serializable
data class SrdSpell(
    @SerialName("index") val index: String,
    @SerialName("name") val name: String,
    @SerialName("desc") val desc: List<String>,
    @SerialName("higher_level") val higherLevel: List<String>? = null,
    @SerialName("range") val range: String,
    @SerialName("components") val components: List<Component>,
    @SerialName("material") val material: String? = null,
    @SerialName("duration") val duration: String,
    @SerialName("concentration") val concentration: Boolean,
    @SerialName("casting_time") val castingTime: String,
    @SerialName("level") val level: Int,
    @Serializable(with = SrdDamageListSerializer::class)
    @SerialName("damage") val damage: List<SrdDamage>? = null,
    @SerialName("dc") val dc: SrdDc? = null,
    @SerialName("heal_at_slot_level") val healAtSlotLevel: Map<String, DiceRoll>? = null,
    @SerialName("area_of_effect") val areaOfEffect: SrdAreaOfEffect? = null,
    @SerialName("school") val school: SrdReference? = null,
)

object SrdDamageListSerializer : JsonTransformingSerializer<List<SrdDamage>>(ListSerializer(SrdDamage.serializer())) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
        element as? JsonArray ?: JsonArray(listOf(element))
}

@Serializable
data class SrdDamage(
    @SerialName("damage_type") val damageType: SrdReference? = null,
    @SerialName("damage_at_slot_level") val damageAtSlotLevel: Map<String, DiceRoll>? = null,
    @SerialName("damage_at_character_level") val damageAtCharacterLevel: Map<String, DiceRoll>? = null
)

@Serializable
data class SrdReference(
    @SerialName("index") val index: String,
    @SerialName("name") val name: String,
)
