package com.veldekar.pages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.data.add
import com.varabyte.kobweb.core.init.InitRoute
import com.varabyte.kobweb.core.init.InitRouteContext
import com.varabyte.kobweb.core.layout.Layout
import com.varabyte.kobweb.silk.style.toAttrs
import com.veldekar.HeadlineTextStyle
import com.veldekar.charts.ChartResources
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.components.widgets.ChartJs
import kotlinx.browser.window
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Text
import org.w3c.dom.MediaQueryListEvent
import org.w3c.dom.events.Event

private const val MOBILE_MEDIA_QUERY = "(max-width: 767.98px)"
private const val MOBILE_BAR_ROW_HEIGHT_PX = 34
private const val MOBILE_CHART_CHROME_HEIGHT_PX = 64
private const val MOBILE_CHART_MIN_HEIGHT_PX = 360

@InitRoute
fun initSessionBarChartPage(ctx: InitRouteContext) {
    ctx.data.add(
        PageLayoutData(
            title = "Session Chart",
            ogTitle = "Veldekar Session Chart",
            ogDescription = "Bar chart showing the number of D&D sessions per season over time.",
            ogImage = "images/session-chart-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "Bar chart showing sessions per season"
        )
    )
}

@Page
@Layout(".components.layouts.PageLayout")
@Composable
fun SessionChartPage() {
    val chartDataList = ChartResources.sessionsByYear()
    var isMobile by remember { mutableStateOf(window.matchMedia(MOBILE_MEDIA_QUERY).matches) }

    DisposableEffect(Unit) {
        val mediaQuery = window.matchMedia(MOBILE_MEDIA_QUERY)
        val listener: (Event) -> Unit = { event ->
            isMobile = (event as? MediaQueryListEvent)?.matches ?: mediaQuery.matches
        }
        isMobile = mediaQuery.matches
        mediaQuery.addEventListener("change", listener)
        onDispose {
            mediaQuery.removeEventListener("change", listener)
        }
    }

    Column(Modifier.fillMaxWidth().padding(topBottom = 1.cssRem).gap(2.cssRem)) {
        val allDesktopLabels = chartDataList.flatMap { data ->
            listOf(
                "['Winter', '${data.year}']",
                "['Spring', '']",
                "['Summer', '']",
                "['Fall', '']"
            )
        }
        val allMobileLabels = chartDataList.flatMap { data ->
            listOf(
                "'Winter ${data.year}'",
                "'Spring'",
                "'Summer'",
                "'Fall'"
            )
        }
        val allData = chartDataList.flatMap { (val winter, val spring, val summer, val fall) ->
            listOf(winter, spring, summer, fall)
        }
        val allFullTitles = chartDataList.flatMap { data ->
            listOf(
                "'Winter ${data.year}'",
                "'Spring ${data.year}'",
                "'Summer ${data.year}'",
                "'Fall ${data.year}'"
            )
        }

        // Drop trailing zero-session seasons so we don't display future seasons
        val lastNonZeroIndex = allData.indexOfLast { it > 0 }
        val endIndex = if (lastNonZeroIndex >= 0) lastNonZeroIndex + 1 else allData.size

        val labelsJson = (if (isMobile) allMobileLabels else allDesktopLabels).take(endIndex).joinToString(",")
        val dataJson = allData.take(endIndex).joinToString(",")
        val fullTitles = allFullTitles.take(endIndex).joinToString(",")

        // Define markers for significant events
        val minYear = chartDataList.firstOrNull()?.year ?: 0
        val markers = listOf(
            // Triple(2025, 1, "G7 in Canada"), // Example: Year, Season Index (0=W, 1=Spr, 2=Sum, 3=Fall), Label
            Triple(2026, 2, "World Cup")
        )

        val annotationsJson = markers.mapIndexedNotNull { i, (val year = first, val seasonIndex = second, val label = third) ->
            if (year < minYear) return@mapIndexedNotNull null

            val index = (year - minYear) * 4 + seasonIndex
            val scaleId = if (isMobile) "y" else "x"
            val labelPosition = if (isMobile) "end" else "start"
            val fontSize = if (isMobile) 11 else 12
            val paddingJson = if (isMobile) "{ top: 3, bottom: 3, left: 6, right: 6 }" else "6"

            // language=javascript
            """
                line$i: {
                    type: 'line',
                    scaleID: '$scaleId',
                    value: $index,
                    borderColor: '#ef4444',
                    borderWidth: 2,
                    borderDash: [6, 6],
                    label: {
                        content: '$label',
                        display: true,
                        position: '$labelPosition',
                        backgroundColor: 'rgba(239, 68, 68, 0.9)',
                        font: {
                            size: $fontSize,
                            weight: 'bold'
                        },
                        padding: $paddingJson
                    }
                }
            """
        }.joinToString(",\n")

        val scalesJson = if (isMobile) {
            // language=javascript
            """
                x: {
                    beginAtZero: true,
                    grace: '15%',
                    ticks: {
                        precision: 0
                    }
                },
                y: {
                    ticks: {
                        autoSkip: false,
                        font: {
                            size: 12
                        }
                    },
                    grid: {
                        color: function(context) {
                            if (context.index % 4 === 0) {
                                return window.Chart.defaults.borderColor;
                            }
                            return 'transparent';
                        }
                    }
                }
            """.trimIndent()
        } else {
            // language=javascript
            """
                y: {
                    grace: '15%'
                },
                x: {
                    ticks: {
                        autoSkip: false,
                        maxRotation: 0,
                        minRotation: 0,
                        font: {
                            size: 12
                        }
                    },
                    grid: {
                        color: function(context) {
                            if (context.index % 4 === 0) {
                                return window.Chart.defaults.borderColor;
                            }
                            return 'transparent';
                        }
                    }
                }
            """.trimIndent()
        }

        val indexAxis = if (isMobile) "y" else "x"

        // language=javascript
        val chartConfig = """
            {
                type: 'bar',
                data: {
                    labels: [$labelsJson],
                    datasets: [{
                        label: 'Sessions',
                        data: [$dataJson],
                        backgroundColor: '#3b82f6',
                        borderRadius: 4
                    }]
                },
                options: {
                    indexAxis: '$indexAxis',
                    responsive: true,
                    maintainAspectRatio: false,
                    scales: {
                        $scalesJson
                    },
                    plugins: {
                        legend: { display: false },
                        title: { display: false },
                        tooltip: {
                            callbacks: {
                                title: function(context) {
                                    const titles = [$fullTitles];
                                    return titles[context[0].dataIndex];
                                }
                            }
                        },
                        annotation: {
                            annotations: {
                                $annotationsJson
                            }
                        }
                    }
                }
            }
        """.trimIndent()

        val mobileChartHeightPx = maxOf(
            MOBILE_CHART_MIN_HEIGHT_PX,
            endIndex * MOBILE_BAR_ROW_HEIGHT_PX + MOBILE_CHART_CHROME_HEIGHT_PX
        )
        val chartModifier = if (isMobile) Modifier.height(mobileChartHeightPx.px) else Modifier

        ChartSection("Sessions per Season") {
            ChartJs(chartConfig, modifier = chartModifier)
        }
    }
}

@Composable
fun ChartSection(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().gap(1.cssRem)) {
        H1(HeadlineTextStyle.toAttrs()) {
            Text(title)
        }
        content()
    }
}
