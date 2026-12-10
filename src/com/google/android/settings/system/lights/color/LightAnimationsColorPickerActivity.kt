/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.settings.system.lights.color

import android.content.Intent
import android.graphics.Color.TRANSPARENT
import android.graphics.Color.WHITE
import android.os.Bundle
import android.provider.ContactsContract
import android.util.Slog
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.android.settings.SettingsActivity
import com.google.android.settings.R
import com.google.android.settings.system.lights.LightAnimationsSettingsActivity
import com.google.android.settings.system.lights.domain.LightAnimationSettingStore

// ???: R8 inlined these constants; their names aren't recoverable.
private const val TAG = "ColorPickerActivity"
private const val EXTRA_CONTACT_NAME = "contact_name"
private const val EXTRA_LIGHT_COLOR = "light_color"
private const val EXTRA_LIGHT_COLOR_NAME = "light_color_name"
private const val EXTRA_MODE_NIGHT = "mode_night"
private const val EXTRA_LIGHT_CALLS_ENABLED = "light_calls_enabled"
private const val EXTRA_LIGHT_MESSAGES_ENABLED = "light_messages_enabled"
private const val KEY_FAVORITE_CALLS = "light_animations_favorite_calls"
private const val KEY_FAVORITE_MESSAGES = "light_animations_favorite_messages"
private const val DISABLED_ALPHA = 0.4f

private val COLOR_CIRCLE_SIZE = 56.dp
private val COLOR_CIRCLE_INNER_SIZE = 44.dp
private val COLOR_CIRCLE_BORDER_THICKNESS = 3.dp
private val COLOR_CIRCLE_SPACING_HORIZONTAL = 16.dp
private val COLOR_CIRCLE_SPACING_VERTICAL = 8.dp

/**
 * Bottom sheet that lets other apps pick the HiLight color of a contact. The color comes in and
 * goes back as the `light_color` and `light_color_name` extras.
 */
class LightAnimationsColorPickerActivity : ComponentActivity() {

    private lateinit var viewModel: LightAnimationsColorPickerViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel =
            ViewModelProvider(
                this,
                LightAnimationsColorPickerViewModel.Factory(
                    LightsController(applicationContext),
                    LightAnimationsColorPickerLogger(),
                    LightAnimationColorProvider(applicationContext),
                    LightAnimationSettingStore(applicationContext),
                ),
            )[LightAnimationsColorPickerViewModel::class.java]
        if (savedInstanceState == null) {
            parseIntent(intent, viewModel.defaultColorInt)
        }
        setContent {
            val modeNight by viewModel.modeNight.collectAsState()
            val colorScheme =
                if (shouldUseDarkTheme(modeNight)) {
                    dynamicDarkColorScheme(LocalContext.current)
                } else {
                    dynamicLightColorScheme(LocalContext.current)
                }
            MaterialTheme(colorScheme = colorScheme) {
                ColorPickerScreen(
                    viewModel = viewModel,
                    onDone = ::finishWithResult,
                    onCancel = ::finishWithCancel,
                    onOpenSettings = ::openSettings,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.logStarted()
        parseIntent(intent, viewModel.defaultColorInt)
    }

    private fun parseIntent(intent: Intent?, defaultColor: Int) {
        if (intent == null) {
            viewModel.updateState(null, defaultColor, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            return
        }
        val contactName = intent.getStringExtra(EXTRA_CONTACT_NAME)
        val colorName = intent.getStringExtra(EXTRA_LIGHT_COLOR_NAME)
        val color =
            when {
                colorName == ContactsContract.COLOR_NONE -> TRANSPARENT
                colorName != null ->
                    viewModel.displayColors
                        .find { it.name.equals(colorName, ignoreCase = true) }
                        ?.colorInt
                        ?: run {
                            Slog.w(TAG, "Color not found for name $colorName")
                            colorName.toIntOrNull() ?: defaultColor
                        }
                else -> intent.getIntExtra(EXTRA_LIGHT_COLOR, defaultColor)
            }
        val modeNight =
            intent.getIntExtra(EXTRA_MODE_NIGHT, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        if (viewModel.isMessagingLightsEnabled()) {
            val isEnabled = color != TRANSPARENT
            viewModel.updateState(
                contactName,
                color,
                modeNight,
                intent.getBooleanExtra(EXTRA_LIGHT_CALLS_ENABLED, isEnabled),
                intent.getBooleanExtra(EXTRA_LIGHT_MESSAGES_ENABLED, isEnabled),
            )
        } else {
            viewModel.updateState(contactName, color, modeNight)
        }
    }

    private fun finishWithResult() {
        viewModel.logResultOk()
        val result =
            Intent()
                .putExtra(EXTRA_LIGHT_COLOR, viewModel.getReturnColor())
                .putExtra(EXTRA_LIGHT_COLOR_NAME, viewModel.getReturnColorName())
        if (viewModel.isMessagingLightsEnabled()) {
            result.putExtra(EXTRA_LIGHT_CALLS_ENABLED, viewModel.isCallsEnabled.value)
            result.putExtra(EXTRA_LIGHT_MESSAGES_ENABLED, viewModel.isMessagesEnabled.value)
        }
        setResult(RESULT_OK, result)
        finishAndRemoveTask()
    }

    private fun finishWithCancel() {
        viewModel.logCancelled()
        setResult(RESULT_CANCELED)
        finishAndRemoveTask()
    }

    private fun openSettings(key: String) {
        val args = Bundle().apply { putString(SettingsActivity.EXTRA_FRAGMENT_ARG_KEY, key) }
        startActivity(
            Intent(this, LightAnimationsSettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_FRAGMENT_ARG_KEY, key)
                .putExtra(SettingsActivity.EXTRA_SHOW_FRAGMENT_ARGUMENTS, args)
        )
    }

    override fun onResume() {
        super.onResume()
        if (!viewModel.isMainSwitchEnabled()) {
            finishWithCancel()
            return
        }
        if (viewModel.isMessagingLightsEnabled()) {
            viewModel.refreshSettingsState()
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.stopLights()
    }

    override fun finish() {
        super.finishAndRemoveTask()
    }
}

@Composable
private fun shouldUseDarkTheme(modeNight: Int): Boolean =
    when (modeNight) {
        AppCompatDelegate.MODE_NIGHT_NO -> false
        AppCompatDelegate.MODE_NIGHT_YES -> true
        else -> isSystemInDarkTheme()
    }

@Composable
fun ColorPickerScreen(
    viewModel: LightAnimationsColorPickerViewModel,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    onOpenSettings: (String) -> Unit = {},
) {
    val contactName by viewModel.contactName.collectAsState()
    val isCallsSettingEnabled by viewModel.isCallsSettingEnabled.collectAsState()
    val isMessagesSettingEnabled by viewModel.isMessagesSettingEnabled.collectAsState()
    val isCallsEnabled by viewModel.isCallsEnabled.collectAsState()
    val isMessagesEnabled by viewModel.isMessagesEnabled.collectAsState()
    val isEnabled by viewModel.isEnabled.collectAsState()
    val selectedColor by viewModel.selectedColor.collectAsState()
    val isShowingPreview by viewModel.isShowingPreview.collectAsState()

    ColorPickerBottomSheet(
        contactName = contactName,
        isMessagingLightsEnabled = viewModel.isMessagingLightsEnabled(),
        isCallsSettingEnabled = isCallsSettingEnabled,
        isMessagesSettingEnabled = isMessagesSettingEnabled,
        isCallsEnabled = isCallsEnabled,
        isMessagesEnabled = isMessagesEnabled,
        isEnabled = isEnabled,
        selectedColor = selectedColor,
        colors = viewModel.displayColors,
        isShowingPreview = isShowingPreview,
        onCallsEnabledChange = viewModel::onCallsEnabledChange,
        onMessagesEnabledChange = viewModel::onMessagesEnabledChange,
        onOpenSettings = onOpenSettings,
        onEnabledChange = viewModel::onEnabledChange,
        onColorSelect = viewModel::onColorSelect,
        onPreview = viewModel::previewLights,
        onDone = onDone,
        onCancel = onCancel,
        getContentDescriptionResId = { viewModel.getContentDescriptionResId(it) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerBottomSheet(
    contactName: String?,
    isMessagingLightsEnabled: Boolean,
    isCallsSettingEnabled: Boolean = true,
    isMessagesSettingEnabled: Boolean = true,
    isCallsEnabled: Boolean,
    isMessagesEnabled: Boolean,
    isEnabled: Boolean,
    selectedColor: ConfigColor?,
    colors: List<ConfigColor>,
    isShowingPreview: Boolean,
    onCallsEnabledChange: (Boolean) -> Unit,
    onMessagesEnabledChange: (Boolean) -> Unit,
    onOpenSettings: (String) -> Unit = {},
    onEnabledChange: (Boolean) -> Unit,
    onColorSelect: (ConfigColor) -> Unit,
    onPreview: () -> Unit,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    getContentDescriptionResId: (String) -> Int,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollState.maxValue) {
        if (scrollState.maxValue > 0) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = null,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(scrollState)
                    .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            ColorPickerHeader(contactName, isMessagingLightsEnabled)
            Spacer(Modifier.height(24.dp))
            if (isMessagingLightsEnabled) {
                ColorPickerToggleRow(
                    title = stringResource(R.string.light_animations_calls_title),
                    icon = Icons.Outlined.Call,
                    toggleTestTag = LightAnimationsTestTags.CALLS_TOGGLE,
                    settingsTestTag = LightAnimationsTestTags.CALLS_SETTINGS_BUTTON,
                    isSettingEnabled = isCallsSettingEnabled,
                    checked = isCallsEnabled,
                    onCheckedChange = onCallsEnabledChange,
                    onSettingsClick = { onOpenSettings(KEY_FAVORITE_CALLS) },
                )
                Spacer(Modifier.height(12.dp))
                ColorPickerToggleRow(
                    title = stringResource(R.string.light_animations_messages_title),
                    icon = Icons.AutoMirrored.Outlined.Message,
                    toggleTestTag = LightAnimationsTestTags.MESSAGES_TOGGLE,
                    settingsTestTag = LightAnimationsTestTags.MESSAGES_SETTINGS_BUTTON,
                    isSettingEnabled = isMessagesSettingEnabled,
                    checked = isMessagesEnabled,
                    onCheckedChange = onMessagesEnabledChange,
                    onSettingsClick = { onOpenSettings(KEY_FAVORITE_MESSAGES) },
                )
            } else {
                ColorPickerToggle(contactName, isEnabled, onEnabledChange)
            }
            Spacer(Modifier.height(24.dp))
            ColorPickerSubtitle(contactName, isMessagingLightsEnabled)
            Spacer(Modifier.height(if (isMessagingLightsEnabled) 16.dp else 32.dp))
            ColorGrid(colors, selectedColor, isEnabled, onColorSelect, getContentDescriptionResId)
            Spacer(Modifier.height(32.dp))
            ColorPickerActionButtons(isEnabled, selectedColor, isShowingPreview, onPreview, onDone)
        }
    }
}

@Composable
private fun ColorPickerHeader(contactName: String?, isMessagingLightsEnabled: Boolean) {
    Icon(
        painter = painterResource(R.drawable.ic_light_animations),
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(16.dp))
    val title =
        if (isMessagingLightsEnabled && !contactName.isNullOrBlank()) {
            stringResource(
                R.string.light_animations_picker_title_contact,
                contactName.trim().substringBefore(" "),
            )
        } else {
            stringResource(R.string.light_animations_picker_title)
        }
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 22.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
    )
}

@Composable
private fun ColorPickerSubtitle(contactName: String?, isMessagingLightsEnabled: Boolean) {
    val subtitle =
        if (!isMessagingLightsEnabled && !contactName.isNullOrBlank()) {
            stringResource(
                R.string.light_animations_picker_subtitle,
                contactName.trim().substringBefore(" "),
            )
        } else {
            stringResource(R.string.light_animations_picker_subtitle_no_contact)
        }
    Text(
        text = subtitle,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 14.sp,
    )
}

@Composable
private fun ColorPickerActionButtons(
    isEnabled: Boolean,
    selectedColor: ConfigColor?,
    isShowingPreview: Boolean,
    onPreview: () -> Unit,
    onDone: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onPreview,
                modifier = Modifier.testTag(LightAnimationsTestTags.PREVIEW_BUTTON),
                enabled = isEnabled && selectedColor != null && !isShowingPreview,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
            ) {
                Text(
                    text = stringResource(R.string.light_animations_btn_preview),
                    fontWeight = FontWeight.Medium,
                )
            }
            Button(
                onClick = onDone,
                modifier = Modifier.testTag(LightAnimationsTestTags.DONE_BUTTON),
                enabled = !isEnabled || selectedColor != null,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
            ) {
                Text(
                    text = stringResource(R.string.light_animations_btn_done),
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        AnimatedVisibility(
            visible = isShowingPreview,
            modifier = Modifier.offset(y = (-20).dp),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 4.dp,
            ) {
                Text(
                    text = stringResource(R.string.light_animations_preview_enabled),
                    modifier =
                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp).semantics {
                            liveRegion = LiveRegionMode.Polite
                        },
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun ColorPickerToggleRow(
    title: String,
    icon: ImageVector,
    toggleTestTag: String,
    settingsTestTag: String,
    isSettingEnabled: Boolean = true,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onSettingsClick: () -> Unit = {},
) {
    Surface(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .then(
                    if (!isSettingEnabled) {
                        Modifier.clickable(onClick = onSettingsClick).testTag(settingsTestTag)
                    } else {
                        Modifier
                    }
                ),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(16.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
                if (!isSettingEnabled) {
                    Text(
                        text = stringResource(R.string.light_animations_turn_on_in_settings),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (isSettingEnabled) {
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier =
                        Modifier.semantics { contentDescription = title }.testTag(toggleTestTag),
                    thumbContent =
                        if (checked) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                )
                            }
                        } else {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                )
                            }
                        },
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ColorPickerToggle(
    contactName: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val label =
        if (contactName.isNullOrBlank()) {
            stringResource(R.string.light_animations_turn_on)
        } else {
            contactName
        }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Call,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.light_animations_calls_only),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier =
                    Modifier.semantics { contentDescription = label }
                        .testTag(LightAnimationsTestTags.TOGGLE),
            )
        }
    }
}

@Composable
private fun ColorGrid(
    colors: List<ConfigColor>,
    selectedColor: ConfigColor?,
    isEnabled: Boolean,
    onColorSelect: (ConfigColor) -> Unit,
    getContentDescriptionResId: (String) -> Int,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val maxColumns =
            ((maxWidth + COLOR_CIRCLE_SPACING_HORIZONTAL) /
                    (COLOR_CIRCLE_SIZE + COLOR_CIRCLE_SPACING_HORIZONTAL))
                .toInt()
                .coerceAtLeast(1)
        val rowCount = if (colors.isEmpty()) 1 else (colors.size + maxColumns - 1) / maxColumns
        // Spread the colors evenly over the rows, putting the longer rows last.
        val rows = buildList {
            if (colors.isNotEmpty()) {
                val shortRowSize = colors.size / rowCount
                val shortRowCount = rowCount - colors.size % rowCount
                var start = 0
                for (row in 0 until rowCount) {
                    val size = if (row < shortRowCount) shortRowSize else shortRowSize + 1
                    if (size > 0) {
                        add(colors.subList(start, start + size))
                        start += size
                    }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(COLOR_CIRCLE_SPACING_VERTICAL),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (row in rows) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(COLOR_CIRCLE_SPACING_HORIZONTAL),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (color in row) {
                        ColorCircle(
                            color = color,
                            isSelected = selectedColor == color && isEnabled,
                            enabled = isEnabled,
                            onClick = { if (isEnabled) onColorSelect(color) },
                            contentDescriptionResId = getContentDescriptionResId(color.name),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ColorCircle(
    color: ConfigColor,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    @StringRes contentDescriptionResId: Int,
    modifier: Modifier = Modifier,
) {
    val alpha = if (enabled) 1f else DISABLED_ALPHA
    val description = stringResource(contentDescriptionResId)
    Box(
        modifier =
            modifier
                .size(COLOR_CIRCLE_SIZE)
                .alpha(alpha)
                .clip(CircleShape)
                .semantics {
                    contentDescription = description
                    selected = isSelected
                }
                .testTag(LightAnimationsTestTags.COLOR_CIRCLE_PREFIX + color.name)
                .clickable(enabled = enabled) { onClick() }
                .then(
                    if (isSelected) {
                        Modifier.border(
                            COLOR_CIRCLE_BORDER_THICKNESS,
                            MaterialTheme.colorScheme.primary,
                            CircleShape,
                        )
                    } else {
                        Modifier
                    }
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(COLOR_CIRCLE_INNER_SIZE)
                .clip(CircleShape)
                .then(
                    if (color.colorInt == WHITE) {
                        Modifier.background(
                            Brush.radialGradient(listOf(Color.White, Color(0xFFE2D4C0)))
                        )
                    } else {
                        Modifier.background(Color(color.colorInt))
                    }
                )
        )
    }
}

// ???: R8 inlined these constants; their names aren't recoverable.
object LightAnimationsTestTags {
    const val PREVIEW_BUTTON = "preview_button"
    const val DONE_BUTTON = "done_button"
    const val CALLS_TOGGLE = "calls_toggle"
    const val CALLS_SETTINGS_BUTTON = "calls_settings_button"
    const val MESSAGES_TOGGLE = "messages_toggle"
    const val MESSAGES_SETTINGS_BUTTON = "messages_settings_button"
    const val TOGGLE = "toggle"
    const val COLOR_CIRCLE_PREFIX = "circle_"
}
