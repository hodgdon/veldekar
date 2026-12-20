package com.veldekar.buildlogic

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.FileSpec

internal fun generatedFileSpecBuilder(
    packageName: String,
    fileName: String,
    fileComment: String? = null,
): FileSpec.Builder {
    val builder = FileSpec.builder(packageName, fileName)
        .indent("    ")
        .addAnnotation(
            AnnotationSpec.builder(Suppress::class)
                .useSiteTarget(AnnotationSpec.UseSiteTarget.FILE)
                .addMember("%S", "RedundantVisibilityModifier")
                .build()
        )
    if (fileComment != null) {
        builder.addFileComment(fileComment)
    }
    return builder
}
