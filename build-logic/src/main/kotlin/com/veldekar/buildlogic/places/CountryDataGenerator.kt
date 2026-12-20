package com.veldekar.buildlogic.places

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.veldekar.buildlogic.generatedFileSpecBuilder
import java.io.File
import java.util.Locale

class CountryDataGenerator {
    private val countryInfoType = ClassName("com.veldekar.model", "CountryInfo")
    private val countryNoteType = ClassName("com.veldekar.model", "CountryNote")
    private val listOfMember = MemberName("kotlin.collections", "listOf")
    private val cityCategories = setOf("capital", "city", "free_city")

    fun generate(
        countriesGeoJsonFile: File,
        flagsDir: File,
        flagDimensions: Map<String, Pair<Int, Int>>,
        outputDir: File,
    ) {
        val featureCollection = GeoJsonReader().parseGeoJsonFeatureCollectionText(countriesGeoJsonFile.readText())
        validate(featureCollection, flagsDir, flagDimensions)
        val fileSpec = generateFileSpec(featureCollection, flagDimensions)
        fileSpec.writeTo(outputDir)
    }

    fun generateLeafletCountriesJs(countriesGeoJsonFile: File, outputFile: File) {
        val jsonReader = GeoJsonReader()
        val featureCollection = jsonReader.parseGeoJsonFeatureCollectionText(countriesGeoJsonFile.readText())
        validateFeatures(featureCollection)
        val leafletMap = jsonReader.toLeafletGeoJsonMap(featureCollection)
        val serializedCountries = with(jsonReader) { leafletMap.toText() }
        val serializedCities = jsonReader.toLeafletCitiesJsonText(featureCollection)
        val serializedOverlays = jsonReader.toLeafletOverlaysJsonText(featureCollection)
        val serializedPlaces = jsonReader.toLeafletPlacesJsonText(featureCollection)
        outputFile.parentFile?.mkdirs()
        outputFile.writeText(
            "L.CountrySelect = L.CountrySelect || {};\n" +
                "L.CountrySelect.countries = $serializedCountries;\n" +
                "L.CountrySelect.cities = $serializedCities;\n" +
                "L.CountrySelect.overlays = $serializedOverlays;\n" +
                "L.CountrySelect.places = $serializedPlaces;\n"
        )
    }

    /**
     * Generates a clean standalone Markdown table of countries, capitals, notable cities, and notes.
     */
    fun generatePlacesMarkdown(countriesGeoJsonFile: File, outputFile: File) {
        val featureCollection = GeoJsonReader().parseGeoJsonFeatureCollectionText(countriesGeoJsonFile.readText())
        validateFeatures(featureCollection)

        val sortedFeatures = featureCollection.countryFeatures().sortedBy { feature ->
            checkNotNull(feature.stringProperty("name"))
        }
        val citiesByCountry = featureCollection.features
            .filter { it.category() in cityCategories && it.stringProperty("country") != null }
            .groupBy { checkNotNull(it.stringProperty("country")) }

        val markdown = buildString {
            appendLine("# Places")
            appendLine()
            appendLine("| Country | Capital | Notable Cities | Notes |")
            appendLine("|---------|---------|----------------|-------|")
            for (feature in sortedFeatures) {
                val name = checkNotNull(feature.stringProperty("name"))
                val capital = feature.stringProperty("capital").orEmpty()
                val countryCities = citiesByCountry[name].orEmpty()
                    .sortedBy { it.stringProperty("name").orEmpty() }
                val notableCities = countryCities
                    .filter { it.category() == "city" }
                    .mapNotNull { it.stringProperty("name") }
                    .joinToString(", ")
                val notes = buildCountryNotes(feature, countryCities)
                    .joinToString(" • ") { (label, value) -> "**$label:** $value" }
                appendLine("| $name | $capital | $notableCities | $notes |")
            }
        }

        outputFile.parentFile?.mkdirs()
        outputFile.writeText(markdown)
    }

    fun validate(
        featureCollection: GeoJson.FeatureCollection,
        flagsDir: File,
        flagDimensions: Map<String, Pair<Int, Int>>,
    ) {
        validateFeatures(featureCollection)
        validateFlagsDir(featureCollection, flagsDir, flagDimensions)
    }

    fun validateFeatures(featureCollection: GeoJson.FeatureCollection) {
        val countries = featureCollection.countryFeatures()
        check(countries.isNotEmpty()) {
            "GeoJSON FeatureCollection must contain at least one country feature"
        }

        val seenIds = mutableSetOf<String>()
        val seenNames = mutableSetOf<String>()
        val seenFlags = mutableSetOf<String>()

        for (feature in countries) {
            val id = checkNotNull(feature.id?.takeIf { it.isNotBlank() }) {
                "Country feature is missing a non-blank 'id'"
            }
            check(seenIds.add(id)) {
                "Duplicate country id '$id' in GeoJSON"
            }

            val name = checkNotNull(feature.stringProperty("name")?.takeIf { it.isNotBlank() }) {
                "Country '$id' is missing a non-blank 'name' property"
            }
            check(seenNames.add(name)) {
                "Duplicate country name '$name' in GeoJSON"
            }

            val flag = checkNotNull(feature.stringProperty("flag")?.takeIf { it.isNotBlank() }) {
                "Country '$name' ($id) is missing a non-blank 'flag' property"
            }
            check(!flag.contains("/") && !flag.contains("\\")) {
                "Country '$name' ($id) flag property '$flag' must be a filename without directory paths"
            }
            check(seenFlags.add(flag)) {
                "Duplicate country flag '$flag' in GeoJSON"
            }
        }

        for (feature in featureCollection.features) {
            if (feature.category() in cityCategories) {
                val cityCountry = feature.stringProperty("country")
                if (cityCountry != null) {
                    val cityName = feature.stringProperty("name") ?: feature.id.orEmpty()
                    check(cityCountry in seenNames) {
                        "City '$cityName' references unknown country '$cityCountry'"
                    }
                }
            }
        }
    }

    fun validateFlagsDir(
        featureCollection: GeoJson.FeatureCollection,
        flagsDir: File,
        flagDimensions: Map<String, Pair<Int, Int>>,
    ) {
        check(flagsDir.exists() && flagsDir.isDirectory) {
            "Flags directory does not exist: ${flagsDir.absolutePath}"
        }

        val missingFlags = mutableListOf<String>()
        val missingDimensions = mutableListOf<String>()
        val knownFlagFileNames = mutableSetOf<String>()

        for (feature in featureCollection.countryFeatures()) {
            val name = checkNotNull(feature.stringProperty("name")) {
                "Missing 'name' property for feature '${feature.id}'"
            }
            val flagFileName = checkNotNull(feature.stringProperty("flag")) {
                "Missing 'flag' property for country '$name'"
            }
            knownFlagFileNames.add(flagFileName)

            val flagFile = File(flagsDir, flagFileName)
            if (!flagFile.exists()) {
                missingFlags.add("$flagFileName (for $name)")
            }
            if (findDimensions(flagFileName, flagDimensions) == null) {
                missingDimensions.add("$flagFileName (for $name)")
            }
        }

        check(missingFlags.isEmpty()) {
            missingFlags.joinToString(
                prefix = "The following country flag SVG files are missing in ${flagsDir.absolutePath}:\n",
                separator = "\n",
            ) { "  - $it" }
        }

        val actualSvgFiles = flagsDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("svg", ignoreCase = true) }
            ?.map { it.name }
            ?.sorted()
            .orEmpty()

        val unmappedSvgFiles = actualSvgFiles.filterNot { it in knownFlagFileNames }
        check(unmappedSvgFiles.isEmpty()) {
            unmappedSvgFiles.joinToString(
                prefix = "The following SVG files in ${flagsDir.absolutePath} are not mapped in veldekar.geojson:\n",
                separator = "\n",
            ) { "  - $it" }
        }

        check(missingDimensions.isEmpty()) {
            missingDimensions.joinToString(
                prefix = "Missing measured dimensions for the following country flag SVGs:\n",
                separator = "\n",
            ) { "  - $it" }
        }
    }

    internal fun generateFileSpec(
        featureCollection: GeoJson.FeatureCollection,
        flagDimensions: Map<String, Pair<Int, Int>>,
    ): FileSpec {
        val sortedFeatures = featureCollection.countryFeatures().sortedBy { feature ->
            checkNotNull(feature.stringProperty("flag")).lowercase(Locale.ROOT)
        }
        val citiesByCountry = featureCollection.features
            .filter { it.category() in cityCategories && it.stringProperty("country") != null }
            .groupBy { checkNotNull(it.stringProperty("country")) }

        val countriesListBuilder = CodeBlock.builder()
            .add("%M(\n", listOfMember)
            .indent()

        sortedFeatures.forEachIndexed { index, feature ->
            val name = checkNotNull(feature.stringProperty("name"))
            val flagFileName = checkNotNull(feature.stringProperty("flag"))
            val dimensions = checkNotNull(findDimensions(flagFileName, flagDimensions)) {
                "Missing flag dimensions for $flagFileName"
            }
            val capital = feature.stringProperty("capital")
            val countryCities = citiesByCountry[name].orEmpty()
                .sortedBy { it.stringProperty("name").orEmpty() }
            val notableCities = countryCities
                .filter { it.category() == "city" }
                .mapNotNull { it.stringProperty("name") }
            val notes = buildCountryNotes(feature, countryCities)

            countriesListBuilder.add("%T(\n", countryInfoType)
            countriesListBuilder.indent()
            countriesListBuilder.add("name = %S,\n", name)
            countriesListBuilder.add("flagPath = %S,\n", "/flags/$flagFileName")
            countriesListBuilder.add("flagWidth = %L,\n", dimensions.first)
            countriesListBuilder.add("flagHeight = %L,\n", dimensions.second)
            if (capital != null) {
                countriesListBuilder.add("capital = %S,\n", capital)
            }
            if (notableCities.isNotEmpty()) {
                countriesListBuilder.add("notableCities = %M(", listOfMember)
                notableCities.forEachIndexed { cityIndex, cityName ->
                    if (cityIndex > 0) countriesListBuilder.add(", ")
                    countriesListBuilder.add("%S", cityName)
                }
                countriesListBuilder.add("),\n")
            }
            if (notes.isNotEmpty()) {
                appendCountryNotes(countriesListBuilder, notes)
            }
            countriesListBuilder.unindent()
            countriesListBuilder.add(")")
            if (index < sortedFeatures.size - 1) {
                countriesListBuilder.add(",")
            }
            countriesListBuilder.add("\n")
        }

        countriesListBuilder.unindent()
        countriesListBuilder.add(")")

        val listType = ClassName("kotlin.collections", "List").parameterizedBy(countryInfoType)
        val countriesProperty = PropertySpec.builder("countries", listType)
            .initializer(countriesListBuilder.build())
            .build()

        return generatedFileSpecBuilder(
            packageName = "com.veldekar.data",
            fileName = "CountryData",
            fileComment = "Generated by CountryDataGenerator. Do not edit manually.",
        )
            .addType(
                TypeSpec.objectBuilder("CountryData")
                    .addProperty(countriesProperty)
                    .build()
            )
            .build()
    }

    private fun buildCountryNotes(
        countryFeature: GeoJson.Feature,
        countryCities: List<GeoJson.Feature>,
    ): List<Pair<String, String>> = buildList {
        countryFeature.stringProperty("leader")?.let { add("Leader" to it) }
        countryFeature.stringProperty("population")?.let { add("Population" to it) }
        countryFeature.stringProperty("exports")?.let { add("Exports" to it) }
        for (city in countryCities) {
            val cityName = city.stringProperty("name")
            if (cityName != null) {
                city.stringProperty("leader")?.let { add("$cityName Leader" to it) }
                city.stringProperty("population")?.let { add("$cityName Population" to it) }
            }
        }
    }

    private fun appendCountryNotes(builder: CodeBlock.Builder, notes: List<Pair<String, String>>) {
        builder.add("notes = %M(\n", listOfMember)
        builder.indent()
        notes.forEachIndexed { noteIndex, (label, value) ->
            builder.add("%T(%S, %S)", countryNoteType, label, value)
            if (noteIndex < notes.size - 1) builder.add(",")
            builder.add("\n")
        }
        builder.unindent()
        builder.add("),\n")
    }

    private fun findDimensions(
        flagFileName: String,
        flagDimensions: Map<String, Pair<Int, Int>>,
    ): Pair<Int, Int>? {
        return flagDimensions["flags/$flagFileName"] ?: flagDimensions[flagFileName]
    }
}
