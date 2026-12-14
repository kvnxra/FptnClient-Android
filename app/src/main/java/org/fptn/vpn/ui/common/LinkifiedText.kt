package org.fptn.vpn.ui.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration

@Composable
fun LinkifiedText(
    text: String,
    linkText: String,
    onLinkClick: () -> Unit,
) {
    val start = text.indexOf(linkText)
    val style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
    Text(
        buildAnnotatedString {
            append(text)
            if (start >= 0) {
                addLink(
                    LinkAnnotation.Clickable(linkText, TextLinkStyles(style = style)) { onLinkClick() },
                    start,
                    start + linkText.length,
                )
            }
        },
    )
}
