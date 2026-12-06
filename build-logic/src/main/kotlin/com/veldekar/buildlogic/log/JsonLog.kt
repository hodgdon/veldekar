package com.veldekar.buildlogic.log

import com.veldekar.buildlogic.calendar.VeldekarDate
import kotlinx.datetime.LocalDate
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
@JvmInline
value class JsonLog(val sessions: List<DndSession>) {
    @Serializable
    data class DndSession(
        val date: LocalDate,
        val days: List<Day>,
        val images: List<Image> = emptyList(),
        val additionalImages: List<LabeledImage> = emptyList(),
        val ogImage: String? = null,
        val ogTitle: String? = null,
        val ogDescription: String? = null,
        val isAiText: Boolean = false,
        val isAiImage: Boolean = false,
        val aiHint: String? = null,
    ) {
        @Serializable
        data class Day(
            @Serializable(with = VeldekarDateSerializer::class) val date: VeldekarDate,
            val text: String,
            val cardImage: CardImage? = null,
        ) {
            @Serializable
            data class CardImage(
                val src: String,
            )
        }

        @Serializable
        data class Image(
            val image: String? = null,
            val linkImage: String? = image,
            val video: String? = null,
        )

        @Serializable
        data class LabeledImage(
            val label: String,
            val image: String,
        )
    }
}

@Serializable
data class JsonLogAiEntry(
    val date: LocalDate,
    val title: String? = null,
    val description: String? = null,
    val image: String? = null,
    val aiHint: String? = null,
)

internal object VeldekarDateSerializer : KSerializer<VeldekarDate> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(
        serialName = "VeldekarDate",
        kind = PrimitiveKind.STRING
    )

    override fun serialize(encoder: Encoder, value: VeldekarDate) {
        val season = value.seasonText()
        val dayOfSeason = value.dayOfSeason
        encoder.encodeString("$season $dayOfSeason")
    }

    override fun deserialize(decoder: Decoder): VeldekarDate {
        val (seasonText, dayOfSeasonText) = decoder.decodeString().split(" ")
        @OptIn(ExperimentalStdlibApi::class)
        val season = VeldekarDate.Season.entries.first { it.name.equals(seasonText, ignoreCase = true) }
        return VeldekarDate(
            season = season,
            dayOfSeason = dayOfSeasonText.toInt(10),
        )
    }
}
