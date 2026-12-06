package com.veldekar.components.widgets

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.compose.dom.refScope
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.minHeight
import com.varabyte.kobweb.compose.ui.modifiers.minWidth
import com.varabyte.kobweb.compose.ui.modifiers.setVariable
import com.varabyte.kobweb.silk.components.forms.Button
import com.varabyte.kobweb.silk.components.forms.ButtonVars
import com.veldekar.CircleButtonVariant
import com.veldekar.UncoloredButtonVariant
import org.jetbrains.compose.web.css.em
import org.jetbrains.compose.web.css.px
import org.w3c.dom.HTMLButtonElement

@Composable
fun IconButton(
    onClick: () -> Unit,
    ariaLabel: String? = null,
    ariaExpanded: Boolean? = null,
    modifier: Modifier = Modifier,
    onButtonRef: ((HTMLButtonElement) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Button(
        onClick = { onClick() },
        modifier = Modifier
            .setVariable(ButtonVars.FontSize, 1.em)
            .minWidth(48.px)
            .minHeight(48.px)
            .then(modifier),
        variant = CircleButtonVariant.then(UncoloredButtonVariant),
        ref = if (ariaLabel != null || ariaExpanded != null || onButtonRef != null) {
            refScope<HTMLButtonElement> {
                ref(ariaLabel, ariaExpanded) { element ->
                    if (ariaLabel != null) {
                        element.setAttribute("aria-label", ariaLabel)
                    }
                    if (ariaExpanded != null) {
                        element.setAttribute("aria-expanded", ariaExpanded.toString())
                    }
                    onButtonRef?.invoke(element)
                }
            }
        } else {
            null
        }
    ) {
        content()
    }
}
