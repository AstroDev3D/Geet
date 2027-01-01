package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.components.PearBlurredImage
import com.example.ui.settings.Material3SettingsGroup
import com.example.ui.settings.PreferenceEntry
import com.example.ui.settings.SegmentedPreference
import com.example.ui.settings.SettingsGroupDivider
import com.example.ui.settings.SliderPreference
import com.example.ui.settings.SwitchPreference
import com.example.ui.theme.CoverBannerHeight
import com.example.ui.theme.ThemeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Shared edge-blurred custom Home cover banner used BOTH on [HomeScreen] and inside
 * [CoverPhotoSettingsScreen] live preview so what you adjust matches the Home tab 1:1.
 * Features zero overlay buttons and smooth edge feathering + ambient blur fading into the background.
 */
@Composable
fun EdgeBlurredCoverBanner(
    photoFile: File,
    edgeFade: Float,
    edgeBlur: Float,
    opacity: Float,
    height: Dp,
    backgroundColor: Color = Color.Transparent,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val fade = edgeFade.coerceIn(0f, 1f)
    val blur = edgeBlur.coerceIn(0f, 1f)
    val alpha = opacity.coerceIn(0.3f, 1f)
    val imageKey = remember(photoFile.absolutePath, photoFile.lastModified()) {
        "${photoFile.absolutePath}_${photoFile.lastModified()}"
    }
    val sharpRequest = remember(imageKey, context) {
        ImageRequest.Builder(context)
            .data(photoFile)
            .memoryCacheKey(imageKey)
            .diskCacheKey(imageKey)
            .crossfade(false)
            .build()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
            .then(if (backgroundColor.alpha > 0f) Modifier.background(backgroundColor) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        // 1. Wide soft ambient halo extending to all sides so outer edges dissolve smoothly into background
        if (blur > 0.02f) {
            PearBlurredImage(
                coverData = photoFile,
                cacheKey = imageKey,
                blurWidth = 48,
                blurRadius = (3 + blur * 7f).roundToInt(),
                saturation = 1.15f,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.alpha = (blur * 0.85f * alpha).coerceIn(0f, 1f)
                        scaleX = 1.18f
                        scaleY = 1.18f
                    }
                    .dualEdgeFadeMask(
                        horizontalEdge = 0.05f + fade * 0.26f,
                        verticalTopEdge = 0.03f + fade * 0.16f,
                        verticalBottomEdge = 0.08f + fade * 0.30f,
                    ),
            )
        }

        // 2. Crisp foreground photo with smoothstep feathering on left, right, top & bottom edges
        AsyncImage(
            model = sharpRequest,
            contentDescription = "Home Cover Photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { this.alpha = alpha }
                .dualEdgeFadeMask(
                    horizontalEdge = 0.02f + fade * 0.28f,
                    verticalTopEdge = fade * 0.15f,
                    verticalBottomEdge = 0.05f + fade * 0.34f,
                ),
        )

        // 3. Progressive edge-blur band: keeps center crisp while left & right edges optically blur into background
        if (blur > 0.05f) {
            PearBlurredImage(
                coverData = photoFile,
                cacheKey = imageKey,
                blurWidth = 64,
                blurRadius = (2 + blur * 5f).roundToInt(),
                saturation = 1.05f,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = (blur * 0.88f * alpha).coerceIn(0f, 1f) }
                    .edgeBlurBandMask(
                        horizontalBand = 0.10f + fade * 0.26f,
                        verticalTopEdge = fade * 0.16f,
                        verticalBottomEdge = 0.06f + fade * 0.34f,
                    ),
            )
        }
    }
}

private fun Modifier.dualEdgeFadeMask(
    horizontalEdge: Float,
    verticalTopEdge: Float,
    verticalBottomEdge: Float,
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val hx = horizontalEdge.coerceIn(0f, 0.45f)
        val vt = verticalTopEdge.coerceIn(0f, 0.40f)
        val vb = verticalBottomEdge.coerceIn(0f, 0.48f)
        if (hx > 0.005f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0.00f to Color.Transparent,
                    (hx * 0.25f) to Color.Black.copy(alpha = 0.16f),
                    (hx * 0.50f) to Color.Black.copy(alpha = 0.50f),
                    (hx * 0.75f) to Color.Black.copy(alpha = 0.84f),
                    hx to Color.Black,
                    (1f - hx) to Color.Black,
                    (1f - hx * 0.75f) to Color.Black.copy(alpha = 0.84f),
                    (1f - hx * 0.50f) to Color.Black.copy(alpha = 0.50f),
                    (1f - hx * 0.25f) to Color.Black.copy(alpha = 0.16f),
                    1.00f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
        if (vt > 0.005f || vb > 0.005f) {
            val topEnd = vt.coerceAtLeast(0.004f)
            val botStart = (1f - vb).coerceAtMost(0.996f)
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to if (vt > 0.005f) Color.Transparent else Color.Black,
                    (topEnd * 0.50f) to if (vt > 0.005f) Color.Black.copy(alpha = 0.50f) else Color.Black,
                    topEnd to Color.Black,
                    botStart to Color.Black,
                    (1f - vb * 0.50f).coerceIn(botStart, 0.998f) to if (vb > 0.005f) Color.Black.copy(alpha = 0.50f) else Color.Black,
                    1.00f to if (vb > 0.005f) Color.Transparent else Color.Black,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }

/**
 * Masks the blurred transition copy so the center stays 100% sharp (alpha 0), blur ramps up
 * softly across the left/right edges, and feathers back down to 0 into the background.
 */
private fun Modifier.edgeBlurBandMask(
    horizontalBand: Float,
    verticalTopEdge: Float,
    verticalBottomEdge: Float,
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val bw = horizontalBand.coerceIn(0.06f, 0.44f)
        val peak = (bw * 0.42f).coerceIn(0.02f, bw - 0.02f)
        val vt = verticalTopEdge.coerceIn(0f, 0.40f)
        val vb = verticalBottomEdge.coerceIn(0f, 0.48f)
        drawRect(
            brush = Brush.horizontalGradient(
                0.00f to Color.Transparent,
                (peak * 0.5f) to Color.Black.copy(alpha = 0.35f),
                peak to Color.Black.copy(alpha = 0.85f),
                (bw * 0.72f) to Color.Black.copy(alpha = 0.48f),
                bw to Color.Transparent,
                (1f - bw) to Color.Transparent,
                (1f - bw * 0.72f) to Color.Black.copy(alpha = 0.48f),
                (1f - peak) to Color.Black.copy(alpha = 0.85f),
                (1f - peak * 0.5f) to Color.Black.copy(alpha = 0.35f),
                1.00f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
        if (vt > 0.005f || vb > 0.005f) {
            val topEnd = vt.coerceAtLeast(0.004f)
            val botStart = (1f - vb).coerceAtMost(0.996f)
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to if (vt > 0.005f) Color.Transparent else Color.Black,
                    (topEnd * 0.50f) to if (vt > 0.005f) Color.Black.copy(alpha = 0.50f) else Color.Black,
                    topEnd to Color.Black,
                    botStart to Color.Black,
                    (1f - vb * 0.50f).coerceIn(botStart, 0.998f) to if (vb > 0.005f) Color.Black.copy(alpha = 0.50f) else Color.Black,
                    1.00f to if (vb > 0.005f) Color.Transparent else Color.Black,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }

@Composable
fun CoverPhotoSettingsScreen(
    themeViewModel: ThemeViewModel,
    onBack: () -> Unit,
) {
    val coverPhotoPath by themeViewModel.coverPhotoPath.collectAsStateWithLifecycle()
    val bannerEnabled by themeViewModel.coverBannerEnabled.collectAsStateWithLifecycle()
    val edgeFade by themeViewModel.coverEdgeFade.collectAsStateWithLifecycle()
    val edgeBlur by themeViewModel.coverEdgeBlur.collectAsStateWithLifecycle()
    val opacity by themeViewModel.coverBannerOpacity.collectAsStateWithLifecycle()
    val bannerHeight by themeViewModel.coverBannerHeight.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showCropScreen by remember { mutableStateOf(false) }

    val photoFile = remember(coverPhotoPath) {
        coverPhotoPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            showCropScreen = true
        }
    }

    if (showCropScreen && selectedImageUri != null) {
        CoverPhotoCropScreen(
            imageUri = selectedImageUri!!,
            onDismiss = {
                showCropScreen = false
                selectedImageUri = null
            },
            onCropConfirmed = { croppedFile ->
                themeViewModel.setCoverPhotoPath(croppedFile.absolutePath)
                themeViewModel.setCoverBannerEnabled(true)
                showCropScreen = false
                selectedImageUri = null
            },
        )
        return
    }

    SettingsDetailScaffold(title = "Cover Photo", onBack = onBack) {
        // 1. Live Home-Screen Edge-Blurred Preview
        item(key = "preview") {
            Material3SettingsGroup(
                title = "Live Home Preview",
                footer = "Side edges blur and feather directly into your Home screen background with zero buttons covering your photo.",
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    if (photoFile != null) {
                        EdgeBlurredCoverBanner(
                            photoFile = photoFile,
                            edgeFade = edgeFade,
                            edgeBlur = edgeBlur,
                            opacity = if (bannerEnabled) opacity else 0.25f,
                            height = (bannerHeight.heightDp * 0.78f).dp,
                            backgroundColor = Color.Transparent,
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "No custom cover selected",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // 2. Photo Actions
        item(key = "actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoFile != null) "Change Photo" else "Select Photo", maxLines = 1)
                }

                if (photoFile != null) {
                    OutlinedButton(
                        onClick = {
                            selectedImageUri = Uri.fromFile(photoFile)
                            showCropScreen = true
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Crop", maxLines = 1)
                    }
                }
            }
        }

        // 3. Customization Controls
        item(key = "controls") {
            Material3SettingsGroup(title = "Appearance & Blending") {
                SwitchPreference(
                    title = "Show on Home",
                    subtitle = "Display this cover banner at the top of your Home tab",
                    icon = Icons.Rounded.Visibility,
                    checked = bannerEnabled,
                    enabled = photoFile != null,
                    onCheckedChange = { themeViewModel.setCoverBannerEnabled(it) },
                )
                SettingsGroupDivider()
                SliderPreference(
                    title = "Edge Fade",
                    subtitle = "Feathers left, right, top & bottom borders into the background",
                    icon = Icons.Rounded.Gradient,
                    value = edgeFade,
                    valueRange = 0f..1f,
                    valueLabel = "${(edgeFade * 100).roundToInt()}%",
                    enabled = photoFile != null && bannerEnabled,
                    onValueChange = { themeViewModel.setCoverEdgeFade(it) },
                )
                SettingsGroupDivider()
                SliderPreference(
                    title = "Edge Blur",
                    subtitle = "Soft ambient blur halo diffusing behind the feathered sides",
                    icon = Icons.Rounded.BlurOn,
                    value = edgeBlur,
                    valueRange = 0f..1f,
                    valueLabel = "${(edgeBlur * 100).roundToInt()}%",
                    enabled = photoFile != null && bannerEnabled,
                    onValueChange = { themeViewModel.setCoverEdgeBlur(it) },
                )
                SettingsGroupDivider()
                SliderPreference(
                    title = "Opacity",
                    subtitle = "Control how vibrant or subtle the banner appears on Home",
                    icon = Icons.Rounded.Brightness6,
                    value = opacity,
                    valueRange = 0.3f..1f,
                    valueLabel = "${(opacity * 100).roundToInt()}%",
                    enabled = photoFile != null && bannerEnabled,
                    onValueChange = { themeViewModel.setCoverBannerOpacity(it) },
                )
                SettingsGroupDivider()
                SegmentedPreference(
                    title = "Banner Height",
                    subtitle = "Adjust how tall the cover banner appears on Home",
                    options = CoverBannerHeight.entries.map { it to it.label },
                    selected = bannerHeight,
                    enabled = photoFile != null && bannerEnabled,
                    onSelect = { themeViewModel.setCoverBannerHeight(it) },
                )
            }
        }

        // 4. Reset / Remove
        if (photoFile != null) {
            item(key = "manage") {
                Material3SettingsGroup(title = "Manage") {
                    PreferenceEntry(
                        title = "Reset Adjustments",
                        subtitle = "Restore default edge fade, blur, opacity & balanced height",
                        icon = Icons.Rounded.RestartAlt,
                        showChevron = false,
                        onClick = { themeViewModel.resetCoverBannerAdjustments() },
                    )
                    SettingsGroupDivider()
                    PreferenceEntry(
                        title = "Remove Cover Photo",
                        subtitle = "Deletes the saved Home cover image from app storage",
                        icon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        showChevron = false,
                        onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    runCatching { if (photoFile.exists()) photoFile.delete() }
                                }
                                themeViewModel.setCoverPhotoPath(null)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun CoverPhotoCropScreen(
    imageUri: Uri,
    onDismiss: () -> Unit,
    onCropConfirmed: (File) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    androidx.activity.compose.BackHandler(onBack = onDismiss)

    var sourceBitmap by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(imageUri) { mutableStateOf(true) }
    var loadFailed by remember(imageUri) { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(imageUri) {
        isLoading = true
        loadFailed = false
        val decoded = withContext(Dispatchers.IO) {
            runCatching { decodeBitmapSafely(context, imageUri) }.getOrNull()
        }
        sourceBitmap = decoded
        loadFailed = decoded == null
        isLoading = false
    }

    if (isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }

    val bmp = sourceBitmap
    if (bmp == null || loadFailed) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Could not load selected image.", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                OutlinedButton(onClick = onDismiss) {
                    Text("Close", color = Color.White)
                }
            }
        }
        return
    }

    val bmpWidth = bmp.width.toFloat()
    val bmpHeight = bmp.height.toFloat()

    var scale by remember(bmp) { mutableFloatStateOf(1f) }
    var minScale by remember(bmp) { mutableFloatStateOf(1f) }
    var maxScale by remember(bmp) { mutableFloatStateOf(5f) }
    var panOffset by remember(bmp) { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val screenWidth = constraints.maxWidth.toFloat()
        val screenHeight = constraints.maxHeight.toFloat()

        val marginPx = with(density) { 24.dp.toPx() }
        val cropWidth = (screenWidth - marginPx * 2f).coerceAtLeast(100f)
        val cropHeight = cropWidth * (9f / 16f)

        val cropLeft = (screenWidth - cropWidth) / 2f
        val cropTop = (screenHeight - cropHeight) / 2f
        val cropRect = Rect(cropLeft, cropTop, cropLeft + cropWidth, cropTop + cropHeight)

        LaunchedEffect(cropWidth, cropHeight, bmpWidth, bmpHeight) {
            val initialScale = max(cropWidth / bmpWidth, cropHeight / bmpHeight)
            minScale = initialScale
            scale = initialScale
            maxScale = max(initialScale * 5f, 5f)
            panOffset = Offset.Zero
        }

        fun clampPan(candidatePan: Offset, currentScale: Float): Offset {
            val displayedWidth = bmpWidth * currentScale
            val displayedHeight = bmpHeight * currentScale
            val imageLeft = (screenWidth - displayedWidth) / 2f + candidatePan.x
            val imageRight = imageLeft + displayedWidth
            val imageTop = (screenHeight - displayedHeight) / 2f + candidatePan.y
            val imageBottom = imageTop + displayedHeight
            var dx = candidatePan.x
            var dy = candidatePan.y
            if (imageLeft > cropRect.left) dx -= (imageLeft - cropRect.left)
            if (imageRight < cropRect.right) dx += (cropRect.right - imageRight)
            if (imageTop > cropRect.top) dy -= (imageTop - cropRect.top)
            if (imageBottom < cropRect.bottom) dy += (cropRect.bottom - imageBottom)
            return Offset(dx, dy)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(cropWidth, cropHeight, bmpWidth, bmpHeight, screenWidth, screenHeight) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(minScale, maxScale)
                        scale = newScale
                        panOffset = clampPan(panOffset + pan, newScale)
                    }
                },
        ) {
            val displayedWidth = (bmpWidth * scale).roundToInt()
            val displayedHeight = (bmpHeight * scale).roundToInt()
            val leftPos = ((screenWidth - displayedWidth) / 2f + panOffset.x).roundToInt()
            val topPos = ((screenHeight - displayedHeight) / 2f + panOffset.y).roundToInt()

            AsyncImage(
                model = bmp,
                contentDescription = "Image to Crop",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .offset { IntOffset(leftPos, topPos) }
                    .size(
                        width = with(density) { displayedWidth.toDp() },
                        height = with(density) { displayedHeight.toDp() },
                    ),
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color.Black.copy(alpha = 0.65f), Offset.Zero, Size(size.width, cropRect.top))
                drawRect(Color.Black.copy(alpha = 0.65f), Offset(0f, cropRect.bottom), Size(size.width, size.height - cropRect.bottom))
                drawRect(Color.Black.copy(alpha = 0.65f), Offset(0f, cropRect.top), Size(cropRect.left, cropRect.height))
                drawRect(Color.Black.copy(alpha = 0.65f), Offset(cropRect.right, cropRect.top), Size(size.width - cropRect.right, cropRect.height))
                drawRect(
                    color = Color.White,
                    topLeft = cropRect.topLeft,
                    size = cropRect.size,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                )
                val gridColor = Color.White.copy(alpha = 0.35f)
                val strokeW = 1.dp.toPx()
                val thirdW = cropRect.width / 3f
                val thirdH = cropRect.height / 3f
                drawLine(gridColor, Offset(cropRect.left + thirdW, cropRect.top), Offset(cropRect.left + thirdW, cropRect.bottom), strokeW)
                drawLine(gridColor, Offset(cropRect.left + thirdW * 2f, cropRect.top), Offset(cropRect.left + thirdW * 2f, cropRect.bottom), strokeW)
                drawLine(gridColor, Offset(cropRect.left, cropRect.top + thirdH), Offset(cropRect.right, cropRect.top + thirdH), strokeW)
                drawLine(gridColor, Offset(cropRect.left, cropRect.top + thirdH * 2f), Offset(cropRect.right, cropRect.top + thirdH * 2f), strokeW)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onDismiss,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.5f),
                    contentColor = Color.White,
                ),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Cancel")
            }

            Surface(color = Color.Black.copy(alpha = 0.5f), shape = RoundedCornerShape(16.dp)) {
                Text(
                    text = "16:9 Cover Photo",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            IconButton(
                onClick = {
                    if (isSaving) return@IconButton
                    isSaving = true
                    scope.launch {
                        val cropped = withContext(Dispatchers.IO) {
                            performCrop(bmp, screenWidth, screenHeight, cropRect, scale, panOffset, context)
                        }
                        if (cropped != null) onCropConfirmed(cropped) else isSaving = false
                    }
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                enabled = !isSaving,
            ) {
                if (isSaving) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Check, contentDescription = "Done")
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Surface(color = Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(20.dp)) {
                Text(
                    text = "Pinch to zoom • Drag to reposition",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

private fun decodeBitmapSafely(context: Context, uri: Uri, maxDim: Int = 2048): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
        sampleSize *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        ?: return null

    val orientation = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    return if (degrees != 0f) {
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        rotated
    } else {
        raw
    }
}

private fun performCrop(
    source: Bitmap,
    screenWidth: Float,
    screenHeight: Float,
    cropRect: Rect,
    scale: Float,
    panOffset: Offset,
    context: Context,
): File? {
    var croppedBitmap: Bitmap? = null
    var tmpFile: File? = null
    return try {
        val safeScale = scale.coerceAtLeast(1e-4f)
        val displayedWidth = source.width * safeScale
        val displayedHeight = source.height * safeScale
        val imageLeft = (screenWidth - displayedWidth) / 2f + panOffset.x
        val imageTop = (screenHeight - displayedHeight) / 2f + panOffset.y

        val srcLeft = ((cropRect.left - imageLeft) / safeScale).coerceIn(0f, source.width.toFloat())
        val srcTop = ((cropRect.top - imageTop) / safeScale).coerceIn(0f, source.height.toFloat())
        val srcRight = ((cropRect.right - imageLeft) / safeScale).coerceIn(0f, source.width.toFloat())
        val srcBottom = ((cropRect.bottom - imageTop) / safeScale).coerceIn(0f, source.height.toFloat())

        val leftPx = srcLeft.toInt().coerceIn(0, (source.width - 1).coerceAtLeast(0))
        val topPx = srcTop.toInt().coerceIn(0, (source.height - 1).coerceAtLeast(0))
        val cropWidth = (srcRight - srcLeft).toInt().coerceIn(1, (source.width - leftPx).coerceAtLeast(1))
        val cropHeight = (srcBottom - srcTop).toInt().coerceIn(1, (source.height - topPx).coerceAtLeast(1))

        croppedBitmap = Bitmap.createBitmap(source, leftPx, topPx, cropWidth, cropHeight)
        val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
        // Use a timestamped filename so Coil immediately busts cache on re-crop or photo change
        val targetFile = File(coversDir, "home_cover_${System.currentTimeMillis()}.jpg")
        val tmp = File(coversDir, "${targetFile.name}.tmp").also { tmpFile = it }
        FileOutputStream(tmp).use { out ->
            croppedBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            out.flush()
        }
        if (!tmp.renameTo(targetFile)) {
            tmp.copyTo(targetFile, overwrite = true)
            tmp.delete()
        }
        tmpFile = null
        // Only remove previous cover files after the new image is safely written
        coversDir.listFiles()
            ?.filter { it.name.startsWith("home_cover_") && it.absolutePath != targetFile.absolutePath }
            ?.forEach { runCatching { it.delete() } }
        targetFile
    } catch (e: Exception) {
        tmpFile?.let { runCatching { it.delete() } }
        e.printStackTrace()
        null
    } finally {
        if (croppedBitmap != null && croppedBitmap !== source) {
            croppedBitmap.recycle()
        }
    }
}
