package nerd.tuxmobil.fahrplan.congress.designsystem.texts

import android.view.Gravity.CENTER
import android.view.Gravity.START
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration.Companion.Underline
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import nerd.tuxmobil.fahrplan.congress.BuildConfig
import nerd.tuxmobil.fahrplan.congress.commons.TextResource
import nerd.tuxmobil.fahrplan.congress.commons.TextResource.Empty
import nerd.tuxmobil.fahrplan.congress.commons.TextResource.Html
import nerd.tuxmobil.fahrplan.congress.commons.TextResource.PostalAddress
import nerd.tuxmobil.fahrplan.congress.designsystem.themes.EventFahrplanTheme
import nerd.tuxmobil.fahrplan.congress.extensions.toSpanned
import nerd.tuxmobil.fahrplan.congress.utils.Font
import nerd.tuxmobil.fahrplan.congress.utils.LinkMovementMethodCompat
import nerd.tuxmobil.fahrplan.congress.utils.TypefaceFactory

@Composable
fun TextClickable(
    textResource: TextResource,
    fontSize: TextUnit,
    textAlign: TextAlign,
    onClick: (String) -> Unit = {},
) {
    var vertical = 0.dp
    if (textResource is PostalAddress && textResource.text.isNotEmpty()) {
        vertical = 4.dp
    }
    if (textResource is Html && textResource.html.isNotEmpty()) {
        vertical = 4.dp
    }
    val textColor = LocalContentColor.current
    val textLinkColor = EventFahrplanTheme.colorScheme.textLink

    @Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
    val font = if (BuildConfig.FLAVOR == "ccc40c3") {
        Font.Hack.Regular
    } else {
        Font.Roboto.Light
    }

    Box(Modifier.padding(horizontal = 16.dp, vertical = vertical)) {
        when (textResource) {
            Empty -> Unit
            is PostalAddress -> {
                TextClickableGeneric(
                    text = textResource.text,
                    plainUrl = textResource.text,
                    fontSize = fontSize,
                    textAlign = textAlign,
                    textLinkColor = textLinkColor,
                    onClick = { onClick(textResource.text) },
                )
            }

            is Html -> {
                AndroidView(
                    factory = { context ->
                        TextView(context).apply {
                            movementMethod = LinkMovementMethodCompat.getInstance()
                            setTextColor(textColor.toArgb())
                            setLinkTextColor(textLinkColor.toArgb())
                            gravity = if (textAlign == TextAlign.Center) CENTER else START
                            typeface = TypefaceFactory.getNewInstance(context).getTypeface(font)
                            textSize = fontSize.value
                            text = textResource.html.toSpanned()
                            setLineSpacing(0f, 1.5f)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun TextClickableGeneric(
    text: String,
    plainUrl: String,
    fontSize: TextUnit,
    textAlign: TextAlign,
    textLinkColor: Color,
    onClick: (String) -> Unit,
) {
    if (text.isNotEmpty()) {
        val tag = "URL"
        val annotatedString = buildAnnotatedString {
            withStyle(
                style = SpanStyle(
                    color = textLinkColor,
                    textDecoration = Underline,
                    fontSize = fontSize,
                )
            ) {
                append(text)
            }
            addStringAnnotation(
                tag = tag,
                annotation = plainUrl,
                start = 0,
                end = text.length,
            )
        }

        ClickableText(
            text = annotatedString,
            style = EventFahrplanTheme.typography.bodySmall.copy(
                textAlign = textAlign,
            ),
            onClick = {
                annotatedString
                    .getStringAnnotations(tag = tag, start = it, end = it)
                    .firstOrNull()
                    ?.let { range -> onClick(range.item) }
            }
        )
    }
}

@PreviewLightDark
@Composable
private fun TextClickablePostalAddressPreview() {
    EventFahrplanTheme {
        Box(Modifier.background(EventFahrplanTheme.colorScheme.background)) {
            TextClickable(
                textResource = PostalAddress("Congressplatz 1, 20355 Hamburg"),
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                onClick = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun TextClickableHtmlPreview() {
    EventFahrplanTheme {
        Box(Modifier.background(EventFahrplanTheme.colorScheme.background)) {
            TextClickable(
                textResource = Html("""Design by <a href="https://eventfahrplan.eu">eventfahrplan.eu</a>"""),
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                onClick = {},
            )
        }
    }
}
