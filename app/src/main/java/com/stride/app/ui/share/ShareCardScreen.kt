package com.stride.app.ui.share

import android.Manifest
import android.content.pm.PackageManager
import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.app.R
import com.stride.app.domain.model.AccentColor
import com.stride.app.ui.common.NoInsets
import com.stride.app.ui.common.StrideTopBar
import com.stride.app.ui.detail.ShareUtils
import com.stride.app.ui.settings.ChoiceChips
import com.stride.app.ui.settings.ChoiceOption
import com.stride.app.ui.settings.SettingLabel
import com.stride.app.ui.settings.SettingsSection
import com.stride.app.ui.settings.SwatchChoice
import com.stride.app.ui.settings.SwitchRow
import com.stride.app.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val PREVIEW_SIDE = 960

@Composable
fun ShareCardScreen(
    onBack: () -> Unit,
    viewModel: ShareCardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val activity = state.activity
    val data = remember(activity, state.points, state.units, state.calendarMode) {
        activity?.let { CardData.build(context, it, state.points, state.units, state.calendarMode) }
    }

    // The preview keeps the old picture on screen while the new one is drawn
    val preview by produceState<ImageBitmap?>(initialValue = null, data, options, photo) {
        val current = data
        if (current != null) {
            value = withContext(Dispatchers.Default) {
                ShareCardRenderer.render(context, current, options, PREVIEW_SIDE, checker = true, photo = photo).asImageBitmap()
            }
        }
    }

    val savedText = stringResource(R.string.share_saved)
    val viewText = stringResource(R.string.share_view)
    val failedText = stringResource(R.string.share_failed)
    val photoFailedText = stringResource(R.string.share_photo_failed)
    val cameraMissingText = stringResource(R.string.share_camera_unavailable)
    val deniedText = stringResource(R.string.share_permission_denied)
    val chooserTitle = stringResource(R.string.action_share)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ShareCardEvent.Saved -> {
                    val result = snackbar.showSnackbar(message = savedText, actionLabel = viewText)
                    if (result == SnackbarResult.ActionPerformed) ShareUtils.viewImage(context, event.uri)
                }
                is ShareCardEvent.Share -> ShareUtils.shareImage(context, event.uri, chooserTitle)
                ShareCardEvent.Failed -> snackbar.showSnackbar(failedText)
                ShareCardEvent.PhotoFailed -> snackbar.showSnackbar(photoFailedText)
            }
        }
    }

    // Android 9 and older needs a permission to write into the pictures folder
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val current = data
        if (granted && current != null) {
            viewModel.save(current, options)
        } else if (!granted) {
            scope.launch { snackbar.showSnackbar(deniedText) }
        }
    }

    // The gallery picker needs no permission and the camera app writes into our own cache file
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setPhoto(uri)
    }

    // Kept across a recreation because the camera app can push this screen out of memory
    var cameraTarget by rememberSaveable { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val target = cameraTarget
        cameraTarget = null
        if (taken && target != null) viewModel.setPhoto(target)
    }

    fun onPickGallery() {
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun onTakePhoto() {
        try {
            val target = BackgroundPhotoLoader.createCameraTarget(context)
            cameraTarget = target
            cameraLauncher.launch(target)
        } catch (error: ActivityNotFoundException) {
            cameraTarget = null
            scope.launch { snackbar.showSnackbar(cameraMissingText) }
        } catch (error: IllegalArgumentException) {
            cameraTarget = null
            scope.launch { snackbar.showSnackbar(cameraMissingText) }
        }
    }

    fun onSave() {
        val current = data ?: return
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            viewModel.save(current, options)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = NoInsets,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            StrideTopBar(
                title = stringResource(R.string.share_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { onSave() },
                    enabled = data != null && !busy,
                    modifier = Modifier.weight(1f)
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Text(text = stringResource(R.string.share_save), modifier = Modifier.padding(start = 8.dp))
                }
                FilledTonalButton(
                    onClick = { data?.let { viewModel.share(it, options) } },
                    enabled = data != null && !busy,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(text = stringResource(R.string.action_share), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PreviewBox(image = preview, ratio = options.format.width.toFloat() / options.format.height)

            SettingsSection(title = stringResource(R.string.share_section_size), icon = Icons.Filled.Straighten) {
                ChoiceChips(
                    options = CardFormat.entries.map { ChoiceOption(it, stringResource(formatLabel(it))) },
                    selected = options.format,
                    onSelect = { choice -> viewModel.update { it.copy(format = choice) } }
                )
                Text(
                    text = stringResource(formatHint(options.format)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SettingsSection(title = stringResource(R.string.share_section_background), icon = Icons.Filled.Image) {
                ChoiceChips(
                    options = listOf(
                        ChoiceOption(BackgroundMode.COLOR, stringResource(R.string.share_bg_color)),
                        ChoiceOption(BackgroundMode.PHOTO, stringResource(R.string.share_bg_photo))
                    ),
                    selected = options.background,
                    onSelect = { choice -> viewModel.update { it.copy(background = choice) } }
                )

                if (options.background == BackgroundMode.COLOR) {
                    SettingLabel(title = stringResource(R.string.share_theme))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CardTheme.entries.forEach { theme ->
                            ThemeSwatch(
                                theme = theme,
                                selected = options.theme == theme,
                                label = stringResource(themeLabel(theme)),
                                onClick = { viewModel.update { it.copy(theme = theme) } }
                            )
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilledTonalButton(onClick = { onPickGallery() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(text = stringResource(R.string.share_photo_gallery), modifier = Modifier.padding(start = 8.dp))
                        }
                        FilledTonalButton(onClick = { onTakePhoto() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(text = stringResource(R.string.share_photo_camera), modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    if (photo == null) {
                        Text(
                            text = stringResource(R.string.share_photo_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        SettingLabel(title = stringResource(R.string.share_photo_dim))
                        ChoiceChips(
                            options = PhotoDim.entries.map { ChoiceOption(it, stringResource(dimLabel(it))) },
                            selected = options.photoDim,
                            onSelect = { choice -> viewModel.update { it.copy(photoDim = choice) } }
                        )
                        TextButton(onClick = { viewModel.clearPhoto() }) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(text = stringResource(R.string.share_photo_remove), modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.share_section_style), icon = Icons.Filled.Palette) {
                SettingLabel(title = stringResource(R.string.share_line_color))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = options.lineAccent == null,
                        onClick = { viewModel.update { it.copy(lineAccent = null) } },
                        label = { Text(text = stringResource(R.string.share_auto)) }
                    )
                    AccentColor.entries.forEach { accent ->
                        SwatchChoice(
                            color = Palette.swatch(accent),
                            selected = options.lineAccent == accent,
                            label = stringResource(accentLabel(accent)),
                            enabled = true,
                            onClick = { viewModel.update { it.copy(lineAccent = accent) } }
                        )
                    }
                }

                SettingLabel(title = stringResource(R.string.share_line_width))
                ChoiceChips(
                    options = LineWidth.entries.map { ChoiceOption(it, stringResource(widthLabel(it))) },
                    selected = options.lineWidth,
                    onSelect = { choice -> viewModel.update { it.copy(lineWidth = choice) } }
                )
            }

            SettingsSection(title = stringResource(R.string.share_section_text), icon = Icons.Filled.TextFields) {
                SettingLabel(title = stringResource(R.string.share_font_family))
                ChoiceChips(
                    options = CardFontFamily.entries.map {
                        ChoiceOption(it, stringResource(fontFamilyLabel(it)))
                    },
                    selected = options.fontFamily,
                    onSelect = { family -> viewModel.update { it.copy(fontFamily = family) } }
                )

                SettingLabel(
                    title = stringResource(R.string.share_font_size),
                    subtitle = stringResource(
                        R.string.share_font_size_value,
                        (options.fontScale * 100f).roundToInt()
                    )
                )
                Slider(
                    value = options.fontScale,
                    onValueChange = { value -> viewModel.update { it.copy(fontScale = value) } },
                    valueRange = 0.7f..1.3f,
                    steps = 5
                )

                SettingLabel(title = stringResource(R.string.share_text_alignment))
                ChoiceChips(
                    options = CardTextAlignment.entries.map {
                        ChoiceOption(it, stringResource(textAlignmentLabel(it)))
                    },
                    selected = options.textAlignment,
                    onSelect = { alignment -> viewModel.update { it.copy(textAlignment = alignment) } }
                )

                SettingLabel(title = stringResource(R.string.share_content_position))
                ChoiceChips(
                    options = CardContentPosition.entries.map {
                        ChoiceOption(it, stringResource(contentPositionLabel(it)))
                    },
                    selected = options.contentPosition,
                    onSelect = { position -> viewModel.update { it.copy(contentPosition = position) } }
                )
            }

            SettingsSection(title = stringResource(R.string.share_section_details), icon = Icons.Filled.Tune) {
                SwitchRow(
                    title = stringResource(R.string.share_show_title),
                    checked = options.showTitle,
                    onCheckedChange = { value -> viewModel.update { it.copy(showTitle = value) } }
                )
                SwitchRow(
                    title = stringResource(R.string.share_show_date),
                    checked = options.showDate,
                    onCheckedChange = { value -> viewModel.update { it.copy(showDate = value) } }
                )
                SwitchRow(
                    title = stringResource(R.string.share_show_distance),
                    checked = options.showDistance,
                    onCheckedChange = { value -> viewModel.update { it.copy(showDistance = value) } }
                )
                SwitchRow(
                    title = stringResource(R.string.share_show_moving_time),
                    checked = options.showMovingTime,
                    onCheckedChange = { value -> viewModel.update { it.copy(showMovingTime = value) } }
                )
                SwitchRow(
                    title = stringResource(R.string.share_show_pace),
                    checked = options.showPace,
                    onCheckedChange = { value -> viewModel.update { it.copy(showPace = value) } }
                )
                SwitchRow(
                    title = stringResource(R.string.share_show_elevation),
                    checked = options.showElevation,
                    onCheckedChange = { value -> viewModel.update { it.copy(showElevation = value) } }
                )
                SwitchRow(
                    title = stringResource(R.string.share_show_calories),
                    checked = options.showCalories,
                    onCheckedChange = { value -> viewModel.update { it.copy(showCalories = value) } }
                )
                SwitchRow(
                    title = stringResource(R.string.share_show_route),
                    checked = options.showRoute,
                    onCheckedChange = { value -> viewModel.update { it.copy(showRoute = value) } }
                )
                if (options.showRoute) {
                    SwitchRow(
                        title = stringResource(R.string.share_show_markers),
                        checked = options.showMarkers,
                        onCheckedChange = { value -> viewModel.update { it.copy(showMarkers = value) } }
                    )
                }
                if (options.background == BackgroundMode.COLOR) {
                    SwitchRow(
                        title = stringResource(R.string.share_show_pattern),
                        checked = options.showPattern,
                        onCheckedChange = { value -> viewModel.update { it.copy(showPattern = value) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewBox(image: ImageBitmap?, ratio: Float) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        if (image == null) {
            CircularProgressIndicator(modifier = Modifier.padding(48.dp))
        } else {
            Image(
                bitmap = image,
                contentDescription = stringResource(R.string.share_preview),
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .aspectRatio(ratio)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            )
        }
    }
}

@Composable
private fun ThemeSwatch(theme: CardTheme, selected: Boolean, label: String, onClick: () -> Unit) {
    val colors = themeColors(theme)
    val shape = RoundedCornerShape(16.dp)
    val ring = MaterialTheme.colorScheme.primary
    val quiet = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = Modifier
            .width(64.dp)
            .clickable(role = Role.RadioButton, onClickLabel = label, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(shape)
                .then(
                    if (theme == CardTheme.CLEAR) {
                        Modifier.background(Color(0xFF5A5A5A))
                    } else {
                        Modifier.background(Brush.verticalGradient(listOf(Color(colors.top), Color(colors.bottom))))
                    }
                )
                .border(if (selected) 3.dp else 1.dp, if (selected) ring else quiet, shape)
        ) {
            if (theme == CardTheme.CLEAR) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cell = size.width / 4f
                    for (row in 0 until 4) {
                        for (col in 0 until 4) {
                            if ((row + col) % 2 == 0) {
                                drawRect(
                                    color = Color(0xFF4A4A4A),
                                    topLeft = Offset(col * cell, row * cell),
                                    size = Size(cell, cell)
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

private fun formatLabel(format: CardFormat): Int = when (format) {
    CardFormat.STORY -> R.string.share_format_story
    CardFormat.PORTRAIT -> R.string.share_format_portrait
    CardFormat.SQUARE -> R.string.share_format_square
    CardFormat.WIDE -> R.string.share_format_wide
}

private fun formatHint(format: CardFormat): Int = when (format) {
    CardFormat.STORY -> R.string.share_hint_story
    CardFormat.PORTRAIT -> R.string.share_hint_portrait
    CardFormat.SQUARE -> R.string.share_hint_square
    CardFormat.WIDE -> R.string.share_hint_wide
}

private fun themeLabel(theme: CardTheme): Int = when (theme) {
    CardTheme.NIGHT -> R.string.share_theme_night
    CardTheme.AURORA -> R.string.share_theme_aurora
    CardTheme.SUNSET -> R.string.share_theme_sunset
    CardTheme.PAPER -> R.string.share_theme_paper
    CardTheme.MONO -> R.string.share_theme_mono
    CardTheme.CLEAR -> R.string.share_theme_clear
}

private fun dimLabel(dim: PhotoDim): Int = when (dim) {
    PhotoDim.OFF -> R.string.share_dim_off
    PhotoDim.LIGHT -> R.string.share_dim_light
    PhotoDim.MEDIUM -> R.string.share_dim_medium
    PhotoDim.STRONG -> R.string.share_dim_strong
}

private fun widthLabel(width: LineWidth): Int = when (width) {
    LineWidth.THIN -> R.string.share_width_thin
    LineWidth.NORMAL -> R.string.share_width_normal
    LineWidth.BOLD -> R.string.share_width_bold
}

private fun fontFamilyLabel(fontFamily: CardFontFamily): Int = when (fontFamily) {
    CardFontFamily.STRIDE -> R.string.share_font_stride
    CardFontFamily.SANS -> R.string.share_font_sans
    CardFontFamily.SERIF -> R.string.share_font_serif
    CardFontFamily.MONOSPACE -> R.string.share_font_monospace
}

private fun textAlignmentLabel(alignment: CardTextAlignment): Int = when (alignment) {
    CardTextAlignment.LEFT -> R.string.share_align_left
    CardTextAlignment.CENTER -> R.string.share_align_center
    CardTextAlignment.RIGHT -> R.string.share_align_right
}

private fun contentPositionLabel(position: CardContentPosition): Int = when (position) {
    CardContentPosition.TOP -> R.string.share_position_top
    CardContentPosition.CENTER -> R.string.share_position_center
    CardContentPosition.BOTTOM -> R.string.share_position_bottom
}

private fun accentLabel(accent: AccentColor): Int = when (accent) {
    AccentColor.TEAL -> R.string.accent_teal
    AccentColor.BLUE -> R.string.accent_blue
    AccentColor.PURPLE -> R.string.accent_purple
    AccentColor.ORANGE -> R.string.accent_orange
    AccentColor.ROSE -> R.string.accent_rose
    AccentColor.GREEN -> R.string.accent_green
}
