package com.veldekar.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.data.add
import com.varabyte.kobweb.core.init.InitRoute
import com.varabyte.kobweb.core.init.InitRouteContext
import com.varabyte.kobweb.core.layout.Layout
import com.varabyte.kobweb.silk.components.navigation.Link
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.data.LoreData
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Table
import org.jetbrains.compose.web.dom.Tbody
import org.jetbrains.compose.web.dom.Td
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Th
import org.jetbrains.compose.web.dom.Thead
import org.jetbrains.compose.web.dom.Tr

@InitRoute
fun initGuildsPage(ctx: InitRouteContext) {
    ctx.data.add(
        PageLayoutData(
            title = "Guilds",
            ogTitle = "Veldekar - Guilds",
            ogDescription = "Explore the Magic, Fighter, Thief, and Trade guilds of Veldekar and their headquarters across the realm.",
            ogImage = "ai/guilds-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "Illustration of the Magic, Fighter, Thief, and Trade guilds of Veldekar",
        )
    )
}

@Page
@Layout(".components.layouts.LoreMarkdownLayout")
@Composable
fun GuildsPage() {
    LoreData.guildSections.forEach { section ->
        H2(attrs = { id(section.id) }) {
            Text(section.heading)
        }
        Table {
            Thead {
                Tr {
                    section.specialtyHeader?.let { header ->
                        Th { Text(header) }
                    }
                    Th { Text("Name") }
                    Th { Text("Headquarters") }
                }
            }
            Tbody {
                section.guilds.forEach { guild ->
                    Tr {
                        if (section.specialtyHeader != null) {
                            Td { Text(guild.specialty.orEmpty()) }
                        }
                        Td { Text(guild.name) }
                        Td {
                            guild.headquarters.forEachIndexed { index, segment ->
                                if (index > 0) {
                                    Text(", ")
                                }
                                if (segment.mapHref != null) {
                                    Link(segment.mapHref) {
                                        Text(segment.text)
                                    }
                                } else {
                                    Text(segment.text)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
