package com.veldekar.buildlogic.log

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import java.io.File

class BookmarkGenerator {
    private val bookmarkCategoryType = ClassName("com.veldekar.model", "BookmarkCategory")
    private val bookmarkType = ClassName("com.veldekar.model", "Bookmark")
    private val veldekarDateType = ClassName("com.veldekar.model", "VeldekarDate")
    private val listOfMember = MemberName("kotlin.collections", "listOf")

    fun generate(categories: List<JsonBookmarkCategory>, outputDir: File) {
        val fileSpec = generateFileSpec(categories)
        fileSpec.writeTo(outputDir)
    }

    private fun generateFileSpec(categories: List<JsonBookmarkCategory>): FileSpec {
        val categoriesListBuilder = CodeBlock.builder()
            .add("%M(\n", listOfMember)
            .indent()

        categories.forEachIndexed { catIndex, category ->
            categoriesListBuilder.add("%T(\n", bookmarkCategoryType)
            categoriesListBuilder.indent()
            categoriesListBuilder.add("icon = %S,\n", category.icon)
            categoriesListBuilder.add("title = %S,\n", category.title)

            categoriesListBuilder.add("bookmarks = %M(\n", listOfMember)
            categoriesListBuilder.indent()

            category.items.forEachIndexed { itemIndex, item ->
                categoriesListBuilder.add("%T(\n", bookmarkType)
                categoriesListBuilder.indent()
                categoriesListBuilder.add("icon = %S,\n", item.icon)
                categoriesListBuilder.add("title = %S,\n", item.title)
                categoriesListBuilder.add(
                    "startDate = %T(%S, %L),\n",
                    veldekarDateType,
                    item.start.seasonText(),
                    item.start.dayOfSeason
                )
                if (item.end != null) {
                    categoriesListBuilder.add(
                        "endDate = %T(%S, %L),\n",
                        veldekarDateType,
                        item.end.seasonText(),
                        item.end.dayOfSeason
                    )
                } else {
                    categoriesListBuilder.add("endDate = null,\n")
                }

                categoriesListBuilder.add("targetAnchor = %S\n", item.start.toAnchorId())

                categoriesListBuilder.unindent()
                categoriesListBuilder.add(")")
                if (itemIndex < category.items.size - 1) {
                    categoriesListBuilder.add(",")
                }
                categoriesListBuilder.add("\n")
            }

            categoriesListBuilder.unindent()
            categoriesListBuilder.add(")\n")

            categoriesListBuilder.unindent()
            categoriesListBuilder.add(")")

            if (catIndex < categories.size - 1) {
                categoriesListBuilder.add(",")
            }
            categoriesListBuilder.add("\n")
        }

        categoriesListBuilder.unindent()
        categoriesListBuilder.add(")")

        val listType = ClassName("kotlin.collections", "List").parameterizedBy(bookmarkCategoryType)

        val categoriesProperty = PropertySpec.builder("categories", listType)
            .initializer(categoriesListBuilder.build())
            .build()

        return FileSpec.builder("com.veldekar.data", "TimelineData").indent("    ")
            .addType(
                TypeSpec.objectBuilder("TimelineData")
                    .addProperty(categoriesProperty)
                    .build()
            )
            .build()
    }
}
