package nerd.tuxmobil.fahrplan.congress.details

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.BottomCenter
import androidx.compose.ui.Alignment.Companion.CenterEnd
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Alignment.Companion.TopCenter
import androidx.compose.ui.Alignment.Companion.TopStart
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode.Companion.Polite
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow.Companion.Visible
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import be.digitalia.compose.htmlconverter.HtmlStyle
import be.digitalia.compose.htmlconverter.htmlToAnnotatedString
import be.digitalia.compose.htmlconverter.htmlToString
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownListItems
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.DefaultMarkdownAnimation
import com.mikepenz.markdown.model.markdownPadding
import nerd.tuxmobil.fahrplan.congress.BuildConfig
import nerd.tuxmobil.fahrplan.congress.R
import nerd.tuxmobil.fahrplan.congress.commons.MultiDevicePreview
import nerd.tuxmobil.fahrplan.congress.commons.ScreenMetrics
import nerd.tuxmobil.fahrplan.congress.commons.ToolbarMetrics
import nerd.tuxmobil.fahrplan.congress.commons.useVerticalFloatingToolbar
import nerd.tuxmobil.fahrplan.congress.designsystem.bars.NavigationBarProtection
import nerd.tuxmobil.fahrplan.congress.designsystem.bars.StatusBarProtection
import nerd.tuxmobil.fahrplan.congress.designsystem.buttons.Button
import nerd.tuxmobil.fahrplan.congress.designsystem.buttons.ButtonBox
import nerd.tuxmobil.fahrplan.congress.designsystem.icons.IconDecorative
import nerd.tuxmobil.fahrplan.congress.designsystem.screenstates.Loading
import nerd.tuxmobil.fahrplan.congress.designsystem.templates.NavigationSection
import nerd.tuxmobil.fahrplan.congress.designsystem.templates.NavigationSectionWithContent
import nerd.tuxmobil.fahrplan.congress.designsystem.templates.Scaffold
import nerd.tuxmobil.fahrplan.congress.designsystem.texts.Text
import nerd.tuxmobil.fahrplan.congress.designsystem.themes.EventFahrplanTheme
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsParameter.SessionDetails
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage.Html
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsProperty.MarkupLanguage.Markdown
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsState.Loading
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsState.Success
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsToolbarAction.AddToCalendar
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsToolbarAction.Alarm
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsToolbarAction.Favorite
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsToolbarAction.Feedback
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsToolbarAction.Navigate
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsToolbarAction.Share
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnAudioChannelClick
import nerd.tuxmobil.fahrplan.congress.details.SessionDetailsViewEvent.OnSessionLinkClick
import nerd.tuxmobil.fahrplan.congress.extensions.navigationBarsBottomPadding
import nerd.tuxmobil.fahrplan.congress.extensions.safeContentHorizontalPadding
import nerd.tuxmobil.fahrplan.congress.extensions.toTextUnit
import nerd.tuxmobil.fahrplan.congress.utils.compose.ScrollPosition
import nerd.tuxmobil.fahrplan.congress.utils.compose.rememberAutoHideOnScrollDown

@Composable
internal fun SessionDetailsContent(
    sessionDetailsState: SessionDetailsState,
    showRoomState: Boolean,
    roomStateMessage: String,
    showInSidePane: Boolean,
    onViewEvent: (SessionDetailsViewEvent) -> Unit,
    onBack: () -> Unit,
) {
    val useVerticalToolbar = useVerticalFloatingToolbar(showInSidePane)
    val sessionDetailsPaneTitle = stringResource(R.string.session_details_screen_name)
    Scaffold {
        Box(
            Modifier
                .fillMaxSize()
                .semantics { paneTitle = sessionDetailsPaneTitle },
        ) {
            val scrollState = rememberScrollState()
            val isLoading = sessionDetailsState is Loading
            val scrollModifier = Modifier
                .fillMaxWidth()
                .then(if (isLoading) Modifier.fillMaxHeight() else Modifier)
                .verticalScroll(scrollState)
            Box(
                scrollModifier,
                contentAlignment = if (isLoading) Alignment.Center else TopStart,
            ) {
                when (sessionDetailsState) {
                    Loading -> {
                        NavigationSection(
                            modifier = Modifier.align(TopStart),
                            showInSidePane = showInSidePane,
                            isInDetailsScreen = true,
                            isAboveHeaderDayDate = false,
                            onNavClick = onBack,
                        )
                        Box(Modifier.safeContentHorizontalPadding()) {
                            Loading()
                        }
                    }

                    is Success -> {
                        val session = sessionDetailsState.sessionDetailsParameter as SessionDetails
                        Column(Modifier.fillMaxWidth()) {
                            NavigationSectionWithContent(
                                showInSidePane = showInSidePane,
                                isInDetailsScreen = true,
                                isAboveHeaderDayDate = false,
                                contentLeftOfCloseButton = {
                                    StartsAtAndEndsAt(
                                        modifier = Modifier.widthIn(max = maxWidth),
                                        startsAt = session.startsAt,
                                        endsAt = session.endsAt,
                                    )
                                },
                                contentRightOfBackButton = {
                                    StartsAtAndEndsAt(
                                        startsAt = session.startsAt,
                                        endsAt = session.endsAt,
                                    )
                                },
                                onNavClick = onBack,
                            )
                            SessionDetails(
                                session = session,
                                showRoomState = showRoomState,
                                roomStateMessage = roomStateMessage,
                                useVerticalToolbar = useVerticalToolbar,
                                onViewEvent = onViewEvent,
                            )
                        }
                    }
                }
            }
            val toolbarActions = remember(sessionDetailsState) {
                when (sessionDetailsState) {
                    Loading -> emptyList()
                    is Success -> sessionDetailsState.toolbarActions
                }
            }
            val showToolbar by rememberAutoHideOnScrollDown(
                source = ScrollPosition.Scroll(scrollState),
                enabled = toolbarActions.isNotEmpty() && !useVerticalToolbar,
            )
            if (!showInSidePane) {
                StatusBarProtection(Modifier.align(TopCenter))
            }
            NavigationBarProtection(Modifier.align(BottomCenter))
            if (toolbarActions.isNotEmpty()) {
                SessionDetailsToolbar(
                    modifier = Modifier
                        .align(if (useVerticalToolbar) CenterEnd else BottomCenter),
                    visible = showToolbar,
                    actions = toolbarActions,
                    useVerticalToolbar = useVerticalToolbar,
                    onViewEvent = onViewEvent,
                )
            }
        }
    }
}

private val textLinkStyles: TextLinkStyles
    @Composable
    get() = TextLinkStyles(
        // No font size or weight: links inherit them from the surrounding text, e.g. a heading.
        style = SpanStyle(
            color = EventFahrplanTheme.colorScheme.textLink,
            textDecoration = TextDecoration.Underline,
        ),
        pressedStyle = SpanStyle(
            background = EventFahrplanTheme.colorScheme.textLinkPressedBackground,
        ),
    )

@Composable
fun SessionDetails(
    session: SessionDetails,
    onViewEvent: (SessionDetailsViewEvent) -> Unit,
    showRoomState: Boolean,
    roomStateMessage: String,
    useVerticalToolbar: Boolean,
) {
    val htmlStyle = HtmlStyle(
        textLinkStyles = textLinkStyles,
    )

    SelectionContainer {
        with(session) {
            Column(
                modifier = Modifier
                    .navigationBarsBottomPadding()
                    .padding(ToolbarMetrics.screenContentPaddingValues(useVerticalToolbar))
                    .padding(ScreenMetrics.screenContentPaddingValues())
                    .safeContentHorizontalPadding(),
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.session_details_common_space_between_sections)),
            ) {
                RoomState(showRoomState, roomStateMessage)
                Title(title)
                Subtitle(subtitle)
                Column(Modifier.padding(top = dimensionResource(R.dimen.session_details_extra_space_above_metadata))) {
                    RoomName(roomName)
                    LocationName(location)
                    SpeakerNamesAndLanguages(
                        speakerNamesProperty = speakerNames,
                        speakerCount = speakerCount,
                        languagesProperty = languages,
                    )
                    if (interpretation != null) {
                        MetadataItem(
                            text = interpretation.value.uppercase(),
                            contentDescription = interpretation.contentDescription,
                            icon = interpretation.icon,
                        )
                    }
                    if (isRecordingOptOut) {
                        NotRecorded()
                    }
                }
                Abstract(abstract, htmlStyle)
                Description(description, htmlStyle)
                if (audioChannelUiStates.isNotEmpty()) {
                    Column(Modifier.padding(top = dimensionResource(R.dimen.session_details_extra_space_above_section_header))) {
                        TextSectionHeader(text = stringResource(R.string.session_details_listen))
                        AudioChannels(audioChannelUiStates) { onViewEvent(it) }
                    }
                }
                Links(links, htmlStyle, Modifier.padding(top = dimensionResource(R.dimen.session_details_extra_space_above_section_header)))
                TrackName(trackName, Modifier.padding(top = dimensionResource(R.dimen.session_details_extra_space_above_section_header)))
                SessionLink(
                    sessionLink,
                    htmlStyle,
                    Modifier.padding(top = dimensionResource(R.dimen.session_details_extra_space_above_section_header)),
                    onClick = { onViewEvent(OnSessionLinkClick(it)) },
                )
                Identifiers(this@with, Modifier.padding(top = dimensionResource(R.dimen.session_details_extra_space_above_section_header)))
            }
        }
    }
}

@Composable
private fun StartsAtAndEndsAt(
    startsAt: SessionDetailsProperty<String>,
    endsAt: SessionDetailsProperty<String>,
    modifier: Modifier = Modifier,
) {
    val property = if (endsAt.value.isEmpty()) startsAt else SessionDetailsProperty(
        value = "${startsAt.value} – ${endsAt.value}",
        contentDescription = listOf(startsAt.contentDescription, endsAt.contentDescription)
            .filter { it.isNotEmpty() }
            .joinToString(", "),
    )
    TextLeadingIcon(
        modifier = modifier
            .padding(top = 2.dp), // Horizontal alignment of back arrow + icon + text
        property = property,
        icon = R.drawable.ic_access_time,
    )
}

@Composable
private fun RoomState(showRoomState: Boolean, roomStateMessage: String) {
    if (showRoomState) {
        ButtonBox(
            modifier = Modifier.padding(bottom = 16.dp),
            color = EventFahrplanTheme.colorScheme.sessionDetailsRoomStateInfoBackground
        ) {
            Text(
                modifier = Modifier
                    .semantics {
                        liveRegion = Polite
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                text = roomStateMessage,
                color = EventFahrplanTheme.colorScheme.sessionDetailsRoomStateInfoText,
            )
        }
    }
}

@Composable
private fun Title(
    property: SessionDetailsProperty<String>,
    modifier: Modifier = Modifier,
) {
    if (property.value.isNotEmpty()) {
        @Suppress("KotlinConstantConditions", "SimplifyBooleanWithConstants")
        Text(
            modifier = modifier
                .semantics {
                    contentDescription = property.contentDescription
                },
            text = if (BuildConfig.FLAVOR == "ccc40c3") property.value.uppercase() else property.value,
            style = EventFahrplanTheme.typography.sessionDetailsTitle,
        )
    }
}

@Composable
private fun Subtitle(
    property: SessionDetailsProperty<String>,
    modifier: Modifier = Modifier,
) {
    if (property.value.isNotEmpty()) {
        TextSection(
            modifier = modifier
                .semantics {
                    contentDescription = property.contentDescription
                },
            text = property.value,
            fontSize = dimensionResource(R.dimen.session_details_subtitle).toTextUnit(),
        )
    }
}

@Composable
private fun SpeakerNamesAndLanguages(
    speakerNamesProperty: SessionDetailsProperty<String>,
    speakerCount: Int,
    languagesProperty: SessionDetailsProperty<String>,
    modifier: Modifier = Modifier,
) {
    val text = buildString {
        if (speakerNamesProperty.value.isNotEmpty()) {
            append(speakerNamesProperty.value.uppercase())
        }
        if (speakerNamesProperty.value.isNotEmpty() && languagesProperty.value.isNotEmpty()) {
            append(" ")
        }
        if (languagesProperty.value.isNotEmpty()) {
            append("[${languagesProperty.value.uppercase()}]")
        }
    }
    if (text.isNotEmpty()) {
        MetadataItem(
            modifier = modifier,
            text = text,
            contentDescription = "${speakerNamesProperty.contentDescription}, ${languagesProperty.contentDescription}",
            icon = when {
                speakerCount == 1 -> R.drawable.ic_person
                speakerCount > 1 -> R.drawable.ic_people
                else -> null
            },
        )
    }
}

@Composable
private fun RoomName(
    property: SessionDetailsProperty<String>,
    modifier: Modifier = Modifier,
) {
    if (property.value.isNotEmpty()) {
        MetadataItem(
            modifier = modifier,
            text = property.value.uppercase(),
            contentDescription = property.contentDescription,
            icon = R.drawable.ic_room,
        )
    }
}

@Composable
private fun LocationName(
    property: SessionDetailsProperty<String>,
    modifier: Modifier = Modifier,
) {
    if (property.value.isNotEmpty()) {
        MetadataItem(
            modifier = modifier,
            text = property.value.uppercase(),
            contentDescription = property.contentDescription,
            icon = R.drawable.ic_room,
        )
    }
}

@Composable
private fun NotRecorded(
    modifier: Modifier = Modifier,
) {
    MetadataItem(
        modifier = modifier,
        text = stringResource(R.string.session_details_not_recorded).uppercase(),
        contentDescription = stringResource(R.string.session_details_not_recorded_content_description),
        icon = R.drawable.ic_video_recording_unavailable_outline,
    )
}

@Composable
private fun MetadataItem(
    text: String,
    contentDescription: String,
    @DrawableRes icon: Int?,
    modifier: Modifier = Modifier,
) {
    val fontSize = dimensionResource(R.dimen.session_details_metadata_item).toTextUnit()
    Row(modifier = modifier) {
        if (icon != null) {
            val iconPadding = dimensionResource(R.dimen.session_details_icon_padding)
            // The invisible single-line text gives the box the height of the first text line,
            // so the icon stays vertically centered on it regardless of the text size.
            Box(
                modifier = Modifier.padding(end = iconPadding),
                contentAlignment = Alignment.Center,
            ) {
                DisableSelection {
                    TextSection(
                        modifier = Modifier.clearAndSetSemantics {},
                        text = " ",
                        fontSize = fontSize,
                    )
                }
                IconDecorative(
                    icon = icon,
                    tint = EventFahrplanTheme.colorScheme.sessionDetailBarIcon,
                )
            }
        }
        TextSection(
            modifier = Modifier
                .semantics {
                    this.contentDescription = contentDescription
                },
            text = text,
            fontSize = fontSize,
        )
    }
}

@Composable
private fun Abstract(
    markupLanguage: MarkupLanguage,
    htmlStyle: HtmlStyle,
    modifier: Modifier = Modifier,
) {
    if (markupLanguage.text.isNotEmpty()) {
        Box(modifier = modifier) {
            when (markupLanguage) {
                is Html -> AbstractHtml(
                    text = markupLanguage.text,
                    htmlStyle = htmlStyle,
                )

                is Markdown -> TextMarkdown(
                    text = markupLanguage.text,
                    isAbstract = true,
                )
            }
        }
    }
}

@Composable
private fun AbstractHtml(
    text: String,
    htmlStyle: HtmlStyle,
) {
    val annotatedString = remember(text, htmlStyle) {
        getAnnotatedString(text, htmlStyle)
    }
    if (annotatedString != null) {
        TextSectionHeader(
            text = annotatedString,
        )
    }
}


@Composable
private fun Description(
    markupLanguage: MarkupLanguage,
    htmlStyle: HtmlStyle,
    modifier: Modifier = Modifier,
) {
    if (markupLanguage.text.isNotEmpty()) {
        Box(modifier = modifier) {
            when (markupLanguage) {
                is Html -> DescriptionHtml(
                    text = markupLanguage.text,
                    htmlStyle = htmlStyle,
                )

                is Markdown -> TextMarkdown(
                    text = markupLanguage.text,
                    isAbstract = false,
                )
            }
        }
    }
}

@Composable
private fun DescriptionHtml(
    text: String,
    htmlStyle: HtmlStyle,
) {
    val annotatedString = remember(text, htmlStyle) {
        getAnnotatedString(text, htmlStyle)
    }
    if (annotatedString != null) {
        TextSection(
            text = annotatedString,
        )
    }
}

/**
 * Renders [text] as Markdown. No content description is set on the container: the rendered
 * paragraphs, lists and links expose their own (plain) text to accessibility services. A container
 * content description would be read in addition (twice) and contain the raw Markdown syntax.
 */
@Composable
private fun TextMarkdown(
    text: String,
    isAbstract: Boolean,
    modifier: Modifier = Modifier,
) {
    val bodyStyle = EventFahrplanTheme.typography.bodyLarge.copy(
        fontSize = dimensionResource(R.dimen.session_details_text).toTextUnit(),
        lineHeight = 1.5.em,
    )
    CompositionLocalProvider(LocalMarkdownColors provides markdownColor()) {
        Markdown(
            modifier = modifier,
            content = text,
            colors = LocalMarkdownColors.current,
            typography = markdownTypography(
                h1 = EventFahrplanTheme.typography.sessionDetailsHeadline1,
                h2 = EventFahrplanTheme.typography.sessionDetailsHeadline2,
                h3 = EventFahrplanTheme.typography.sessionDetailsHeadline3,
                h4 = EventFahrplanTheme.typography.sessionDetailsHeadline4,
                h5 = EventFahrplanTheme.typography.sessionDetailsHeadline5,
                h6 = EventFahrplanTheme.typography.sessionDetailsHeadline6,
                text = bodyStyle,
                paragraph = bodyStyle.copy(
                    fontWeight = if (isAbstract) FontWeight.Bold else FontWeight.Normal,
                ),
                ordered = bodyStyle,
                bullet = bodyStyle,
                list = bodyStyle,
                textLink = textLinkStyles,
            ),
            padding = markdownPadding(
                listItemTop = 0.dp,
                listItemBottom = 0.dp,
            ),
            components = markdownComponents(
                unorderedList = unorderedList,
                orderedList = orderedList,
            ),
            // Bug fix to patch broken rendering in tablet details view. Disables animations.
            // See https://github.com/mikepenz/multiplatform-markdown-renderer/issues/330
            animations = DefaultMarkdownAnimation(fun Modifier.(): Modifier = this),
        )
    }
}

@Composable
private fun AudioChannels(
    audioChannelUiStates: List<AudioChannelUiState>,
    onViewEvent: (SessionDetailsViewEvent) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        audioChannelUiStates.forEach { state ->
            Button(
                enabled = state.enabled,
                onClick = { onViewEvent(state.viewEvent) },
            ) {
                Text(
                    text = state.audioChannel.value,
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = state.audioChannel.contentDescription
                    },
                )
            }
        }
    }
}

@Composable
private fun Links(
    links: String,
    htmlStyle: HtmlStyle,
    modifier: Modifier = Modifier,
) {
    val annotatedString = remember(links, htmlStyle) {
        getAnnotatedString(links, htmlStyle)
    }
    if (annotatedString != null) {
        Column(modifier = modifier) {
            TextSectionHeader(
                text = stringResource(R.string.session_details_section_title_links),
            )
            TextSection(
                text = annotatedString,
            )
        }
    }
}

@Composable
private fun TrackName(
    trackName: String,
    modifier: Modifier = Modifier,
) {
    if (trackName.isNotEmpty()) {
        val headerText = stringResource(R.string.session_details_section_title_track)
        Column(modifier = modifier
            // Replace the header and value texts: merging them would be read twice
            .clearAndSetSemantics {
                contentDescription = "$headerText: $trackName"
            }
        ) {
            TextSectionHeader(
                text = headerText,
            )
            TextSection(
                text = trackName,
            )
        }
    }
}

@Composable
private fun SessionLink(
    sessionLink: String,
    htmlStyle: HtmlStyle,
    modifier: Modifier = Modifier,
    onClick: (String) -> Unit,
) {
    val annotatedString = remember(sessionLink, htmlStyle) {
        getAnnotatedString(
            html = sessionLink,
            htmlStyle = htmlStyle,
            // Overwrite default link handler to open link externally
            linkInteractionListener = { link ->
                if (link is LinkAnnotation.Url) {
                    onClick(link.url)
                }
            },
        )
    }
    if (annotatedString != null) {
        val headerText = stringResource(R.string.session_details_section_title_session_online)
        val plainSessionLink = remember(sessionLink) { htmlToString(sessionLink) }
        val url = remember(annotatedString) {
            annotatedString.getLinkAnnotations(0, annotatedString.length)
                .firstNotNullOfOrNull { it.item as? LinkAnnotation.Url }
                ?.url
        }
        Column(modifier = modifier
            // Replace the header and link texts: merging them would be read twice.
            // The cleared link action is provided by the onClick action instead.
            .clearAndSetSemantics {
                contentDescription = "$headerText: $plainSessionLink"
                if (url != null) {
                    onClick {
                        onClick(url)
                        true
                    }
                }
            }
        ) {
            TextSectionHeader(
                text = headerText,
            )
            TextSection(
                text = annotatedString,
            )
        }
    }
}

@Composable
private fun Identifiers(
    sessionDetails: SessionDetails,
    modifier: Modifier = Modifier,
) {
    val headerText = stringResource(R.string.session_details_section_title_identifiers)
    Column(modifier = modifier
        // Replace the header and value texts: merging them would be read twice
        .clearAndSetSemantics {
            contentDescription = "$headerText: ${sessionDetails.id.contentDescription}"
        }
    ) {
        TextSectionHeader(
            text = headerText,
        )
        TextSection(
            text = sessionDetails.id.value.uppercase(),
        )
    }
}

@Composable
private fun TextLeadingIcon(
    property: SessionDetailsProperty<String>,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = CenterVertically
    ) {
        val iconPadding = dimensionResource(R.dimen.session_details_icon_padding)
        IconDecorative(
            modifier = Modifier
                .padding(start = iconPadding, end = iconPadding, bottom = iconPadding),
            icon = icon,
            tint = EventFahrplanTheme.colorScheme.sessionDetailBarIcon,
        )
        Text(
            modifier = Modifier
                .semantics {
                    contentDescription = property.contentDescription
                },
            text = property.value.uppercase(),
            fontSize = dimensionResource(R.dimen.session_detailbar_text).toTextUnit(),
            color = EventFahrplanTheme.colorScheme.sessionDetailBarText,
            overflow = Visible,
            maxLines = 1,
        )
    }
}

@Composable
private fun TextSectionHeader(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
) {
    TextSection(
        modifier = modifier,
        text = text,
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        lineHeight = lineHeight,
    )
}

@Composable
private fun TextSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
) {
    TextSection(
        modifier = modifier,
        text = text,
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        lineHeight = lineHeight,
    )
}

@Composable
private fun TextSection(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
) {
    Text(
        modifier = modifier,
        text = text,
        fontSize = if (fontSize == TextUnit.Unspecified) dimensionResource(R.dimen.session_details_text).toTextUnit() else fontSize,
        fontWeight = fontWeight,
        lineHeight = lineHeight,
    )
}

@Composable
private fun TextSection(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
) {
    Text(
        modifier = modifier,
        text = text,
        fontSize = if (fontSize == TextUnit.Unspecified) dimensionResource(R.dimen.session_details_text).toTextUnit() else fontSize,
        fontWeight = fontWeight,
        lineHeight = lineHeight,
    )
}

private val unorderedList: @Composable (MarkdownComponentModel) -> Unit = { model ->
    MarkdownListItems(model.content, model.node, bullet = { _, _, _ ->
        Text(
            text = "⦁ ",
            color = EventFahrplanTheme.colorScheme.listItemPrefixSymbol,
            modifier = Modifier.size(dimensionResource(R.dimen.session_details_text_bullet)),
        )
    })
}

private val orderedList: @Composable (MarkdownComponentModel) -> Unit = {
    MarkdownListItems(it.content, it.node, bullet = { index, _, _ ->
        Text(
            text = "${index + 1}. ",
            color = EventFahrplanTheme.colorScheme.listItemPrefixSymbol,
        )
    })
}

private fun getAnnotatedString(
    html: String,
    htmlStyle: HtmlStyle,
    linkInteractionListener: LinkInteractionListener? = null,
): AnnotatedString? {
    val annotatedString = htmlToAnnotatedString(
        html = html.trim(),
        compactMode = true,
        style = htmlStyle,
        linkInteractionListener = linkInteractionListener,
    )
    return annotatedString.takeIf { it.isNotBlank() }
}

@MultiDevicePreview
@Composable
private fun SessionDetailsContentPreview() {
    EventFahrplanTheme {
        SessionDetailsContent(
            sessionDetailsState = Success(
                SessionDetails(
                    id = SessionDetailsProperty(stringResource(R.string.placeholder_session_id), ""),
                    title = SessionDetailsProperty(stringResource(R.string.placeholder_session_title), ""),
                    subtitle = SessionDetailsProperty(stringResource(R.string.placeholder_session_subtitle), ""),
                    speakerNames = SessionDetailsProperty(stringResource(R.string.placeholder_session_speakers), ""),
                    speakerCount = 2,
                    languages = SessionDetailsProperty(stringResource(R.string.placeholder_session_languages), ""),
                    abstract = Markdown(stringResource(R.string.placeholder_session_abstract)),
                    description = Markdown(stringResource(R.string.placeholder_session_description)),
                    trackName = stringResource(R.string.placeholder_session_track),
                    interpretation = SessionDetailsIconProperty(
                        value = stringResource(R.string.session_details_interpreted_into, "Polish"),
                        contentDescription = "",
                        icon = R.drawable.ic_c3lingo,
                    ),
                    audioChannelUiStates = listOf(
                        AudioChannelUiState(
                            audioChannel = SessionDetailsProperty("Polish", "Listen in Polish"),
                            enabled = true,
                            viewEvent = OnAudioChannelClick("https://audio.c3lingo.org/#Saal_1_2_More"),
                        ),
                    ),
                    links = stringResource(R.string.placeholder_session_links),
                    startsAt = SessionDetailsProperty(stringResource(R.string.placeholder_session_date), ""),
                    endsAt = SessionDetailsProperty("6:00 PM", ""),
                    roomName = SessionDetailsProperty(stringResource(R.string.placeholder_session_location), ""),
                    location = SessionDetailsProperty(stringResource(R.string.placeholder_session_location_name), ""),
                    isRecordingOptOut = true,
                    sessionLink = stringResource(R.string.placeholder_session_online),
                ),
                toolbarActions = listOf(
                    Favorite(false),
                    Alarm(false),
                    Feedback,
                    AddToCalendar,
                    Share.Direct,
                    Navigate,
                ),
            ),
            showInSidePane = false,
            onViewEvent = {},
            showRoomState = true,
            roomStateMessage = stringResource(R.string.room_state_text),
            onBack = {},
        )
    }
}

private const val EXAMPLE_MARKDOWN = """# About
 - In this session you learn how to build the [38C3 Fahrplan app for Android](https://eventfahrplan.eu) yourself.
 - You learn how to customize colors and graphics, enable or disable certain features, translate the app or even prepare the app for your own event.

 # Language
 - I will talk in English to reach most people.
 - Ich werde auf Englisch sprechen, um die Mehrzahl der Menschen zu erreichen.

 # Requirements
 1. Some experience with Android, Kotlin, Git is helpful.
 2. Bring your own Android smartphone or tablet (minimum Android 5, Lollipop).
 3. Bring your own USB cable fitting with your Android device & computer.
 4. Bring your own computer with [Android Studio (latest stable)](https://developer.android.com/studio) installed.
 5. Have the project **already cloned** to your machine. ⚠️ Here is the [source code](https://github.com/EventFahrplan/EventFahrplan)
 6. Build the project at least once to download the Android SDK and libraries **before** you come. ⚠️ This will take some time!

 # Your ideas
 - I am looking forward to getting to know your ideas shared with everyone. Let them become reality!"""

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 411, heightDp = 891)
@Composable
private fun TextMarkdownPreview() {
    EventFahrplanTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(16.dp),
        ) {
            TextMarkdown(
                text = EXAMPLE_MARKDOWN,
                isAbstract = false,
            )
        }
    }
}

private const val EXAMPLE_HTML = """<h1>About</h1>
<ul>
    <li>In this session, you will learn how to build the <a href="https://eventfahrplan.eu">38C3 Fahrplan app for Android</a> yourself.</li>
    <li>You will learn how to customize colors and graphics, enable or disable certain features, translate the app, or even prepare the app for your own event.</li>
</ul>

<h1>Language</h1>
<ul>
    <li>I will talk in English to reach most people.</li>
    <li>Ich werde auf Englisch sprechen, um die Mehrzahl der Menschen zu erreichen.</li>
</ul>

<h1>Requirements</h1>
<ol>
    <li>Some experience with Android, Kotlin, and Git is helpful.</li>
    <li>Bring your own Android smartphone or tablet (minimum Android 5, Lollipop).</li>
    <li>Bring your own USB cable fitting with your Android device & computer.</li>
    <li>Bring your own computer with <a href="https://developer.android.com/studio">Android Studio (latest stable)</a> installed.</li>
    <li>Have the project <strong>already cloned</strong> to your machine. ⚠️ Here is the <a href="https://github.com/EventFahrplan/EventFahrplan">source code</a>.</li>
    <li>Build the project at least once to download the Android SDK and libraries <strong>before</strong> you come. ⚠️ This will take some time!</li>
</ol>

<h1>Your Ideas</h1>
<ul>
    <li>I am looking forward to getting to know your ideas shared with everyone. Let them become reality!</li>
</ul>"""

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun DescriptionHtmlPreview() {
    EventFahrplanTheme {
        DescriptionHtml(
            text = EXAMPLE_HTML,
            htmlStyle = HtmlStyle(
                textLinkStyles = textLinkStyles,
            ),
        )
    }
}

@Preview
@Composable
private fun SessionDetailsContentLoadingPreview() {
    EventFahrplanTheme {
        SessionDetailsContent(
            sessionDetailsState = Loading,
            showInSidePane = false,
            onViewEvent = {},
            showRoomState = false,
            roomStateMessage = stringResource(R.string.room_state_text),
            onBack = {},
        )
    }
}
