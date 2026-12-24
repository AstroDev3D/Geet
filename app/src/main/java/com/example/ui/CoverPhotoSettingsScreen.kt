package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.theme.ThemeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CoverPhotoSettingsScreen(
    themeViewModel: ThemeViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val coverPhotoPath by themeViewModel.coverPhotoPath.collectAsStateWithLifecycle()

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showCropScreen by remember { mutableStateOf(false) }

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
                showCropScreen = false
                selectedImageUri = null
            }
        )
        return
    }

    SettingsDetailScaffold(title = "Cover Photo", onBack = onBack) {
        item {
            SettingsSection(title = "Current Cover") {
                SettingsCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!coverPhotoPath.isNullOrEmpty() && File(coverPhotoPath!!).exists()) {
                                AsyncImage(
                                    model = File(coverPhotoPath!!),
                                    contentDescription = "Current Cover Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "No custom cover set",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        androidx.activity.result.PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (coverPhotoPath != null) "Change Photo" else "Select Photo")
                            }

                            if (!coverPhotoPath.isNullOrEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            coverPhotoPath?.let { path ->
                                                try {
                                                    val file = File(path)
                                                    if (file.exists()) file.delete()
                                                } catch (e: Exception) {
                                                    e.printStackTrace()
                                                }
                                            }
                                            themeViewModel.setCoverPhotoPath(null)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            SettingsSection(title = "Information") {
                SettingsCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "The cover photo is displayed exclusively in the hero banner on the Home screen behind the greeting and quick buttons.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Aspect ratio is locked to 16:9 for optimal composition.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CoverPhotoCropScreen(
    imageUri: Uri,
    onDismiss: () -> Unit,
    onCropConfirmed: (File) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(imageUri) {
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(imageUri)?.use { input ->
                    sourceBitmap = BitmapFactory.decodeStream(input)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    if (isLoading || sourceBitmap == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color.White)
        }
        return
    }

    val bmp = sourceBitmap!!
    val bmpWidth = bmp.width.toFloat()
    val bmpHeight = bmp.height.toFloat()

    var scale by remember { mutableFloatStateOf(1f) }
    var minScale by remember { mutableFloatStateOf(1f) }
    var maxScale by remember { mutableFloatStateOf(5f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val screenWidth = constraints.maxWidth.toFloat()
        val screenHeight = constraints.maxHeight.toFloat()

        // Crop frame dimensions: fixed 16:9 ratio, width has 24dp margins on each side
        val marginPx = 48f
        val cropWidth = (screenWidth - marginPx).coerceAtLeast(100f)
        val cropHeight = cropWidth * (9f / 16f)

        val cropLeft = (screenWidth - cropWidth) / 2f
        val cropTop = (screenHeight - cropHeight) / 2f
        val cropRect = Rect(cropLeft, cropTop, cropLeft + cropWidth, cropTop + cropHeight)

        // Initialize base scale so bitmap fully covers the crop frame
        LaunchedEffect(cropWidth, cropHeight, bmpWidth, bmpHeight) {
            val scaleX = cropWidth / bmpWidth
            val scaleY = cropHeight / bmpHeight
            val initialScale = max(scaleX, scaleY)
            minScale = initialScale
            scale = initialScale
            maxScale = max(initialScale * 5f, 5f)
            panOffset = Offset.Zero
        }

        // Clamp pan so the image always completely covers the crop box
        fun clampPan(candidatePan: Offset, currentScale: Float): Offset {
            val displayedWidth = bmpWidth * currentScale
            val displayedHeight = bmpHeight * currentScale

            // Image center is screen center + candidatePan
            val imageLeft = (screenWidth - displayedWidth) / 2f + candidatePan.x
            val imageRight = imageLeft + displayedWidth
            val imageTop = (screenHeight - displayedHeight) / 2f + candidatePan.y
            val imageBottom = imageTop + displayedHeight

            var dx = candidatePan.x
            var dy = candidatePan.y

            if (imageLeft > cropRect.left) {
                dx -= (imageLeft - cropRect.left)
            }
            if (imageRight < cropRect.right) {
                dx += (cropRect.right - imageRight)
            }
            if (imageTop > cropRect.top) {
                dy -= (imageTop - cropRect.top)
            }
            if (imageBottom < cropRect.bottom) {
                dy += (cropRect.bottom - imageBottom)
            }

            return Offset(dx, dy)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(minScale, maxScale)
                        scale = newScale
                        panOffset = clampPan(panOffset + pan, newScale)
                    }
                }
        ) {
            // Draw Image
            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
            val currentScale = scale
            val displayedWidth = (bmpWidth * currentScale).roundToInt()
            val displayedHeight = (bmpHeight * currentScale).roundToInt()
            val leftPos = ((screenWidth - displayedWidth) / 2f + panOffset.x).roundToInt()
            val topPos = ((screenHeight - displayedHeight) / 2f + panOffset.y).roundToInt()

            AsyncImage(
                model = bmp,
                contentDescription = "Image to Crop",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .offset { IntOffset(leftPos, topPos) }
                    .size(
                        width = (displayedWidth / LocalContext.current.resources.displayMetrics.density).dp,
                        height = (displayedHeight / LocalContext.current.resources.displayMetrics.density).dp
                    )
            )

            // Dim overlay with clear cutout for crop region and grid
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Dim top
                drawRect(
                    color = Color.Black.copy(alpha = 0.65f),
                    topLeft = Offset.Zero,
                    size = Size(size.width, cropRect.top)
                )
                // Dim bottom
                drawRect(
                    color = Color.Black.copy(alpha = 0.65f),
                    topLeft = Offset(0f, cropRect.bottom),
                    size = Size(size.width, size.height - cropRect.bottom)
                )
                // Dim left
                drawRect(
                    color = Color.Black.copy(alpha = 0.65f),
                    topLeft = Offset(0f, cropRect.top),
                    size = Size(cropRect.left, cropRect.height)
                )
                // Dim right
                drawRect(
                    color = Color.Black.copy(alpha = 0.65f),
                    topLeft = Offset(cropRect.right, cropRect.top),
                    size = Size(size.width - cropRect.right, cropRect.height)
                )

                // 16:9 Frame border
                drawRect(
                    color = Color.White,
                    topLeft = cropRect.topLeft,
                    size = cropRect.size,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )

                // Rule of thirds lines
                val oneThirdW = cropRect.width / 3f
                val twoThirdW = cropRect.width * 2f / 3f
                val oneThirdH = cropRect.height / 3f
                val twoThirdH = cropRect.height * 2f / 3f

                val gridColor = Color.White.copy(alpha = 0.35f)
                val gridStroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())

                drawLine(
                    color = gridColor,
                    start = Offset(cropRect.left + oneThirdW, cropRect.top),
                    end = Offset(cropRect.left + oneThirdW, cropRect.bottom),
                    strokeWidth = gridStroke.width
                )
                drawLine(
                    color = gridColor,
                    start = Offset(cropRect.left + twoThirdW, cropRect.top),
                    end = Offset(cropRect.left + twoThirdW, cropRect.bottom),
                    strokeWidth = gridStroke.width
                )
                drawLine(
                    color = gridColor,
                    start = Offset(cropRect.left, cropRect.top + oneThirdH),
                    end = Offset(cropRect.right, cropRect.top + oneThirdH),
                    strokeWidth = gridStroke.width
                )
                drawLine(
                    color = gridColor,
                    start = Offset(cropRect.left, cropRect.top + twoThirdH),
                    end = Offset(cropRect.right, cropRect.top + twoThirdH),
                    strokeWidth = gridStroke.width
                )
            }
        }

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDismiss,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.5f),
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Cancel")
            }

            Surface(
                color = Color.Black.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "16:9 Cover Photo",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            IconButton(
                onClick = {
                    if (isSaving) return@IconButton
                    isSaving = true
                    scope.launch {
                        try {
                            val cropped = withContext(Dispatchers.IO) {
                                performCrop(
                                    source = bmp,
                                    screenWidth = screenWidth,
                                    screenHeight = screenHeight,
                                    cropRect = cropRect,
                                    scale = scale,
                                    panOffset = panOffset,
                                    context = context
                                )
                            }
                            if (cropped != null) {
                                onCropConfirmed(cropped)
                            } else {
                                isSaving = false
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            isSaving = false
                        }
                    }
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.Check, contentDescription = "Done")
                }
            }
        }

        // Bottom hint
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = "Pinch to zoom • Drag to reposition",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

private fun performCrop(
    source: Bitmap,
    screenWidth: Float,
    screenHeight: Float,
    cropRect: Rect,
    scale: Float,
    panOffset: Offset,
    context: Context
): File? {
    try {
        val displayedWidth = source.width * scale
        val displayedHeight = source.height * scale

        val imageLeft = (screenWidth - displayedWidth) / 2f + panOffset.x
        val imageTop = (screenHeight - displayedHeight) / 2f + panOffset.y

        // Calculate source rectangle corresponding to cropRect
        val srcLeft = ((cropRect.left - imageLeft) / scale).coerceIn(0f, source.width.toFloat())
        val srcTop = ((cropRect.top - imageTop) / scale).coerceIn(0f, source.height.toFloat())
        val srcRight = ((cropRect.right - imageLeft) / scale).coerceIn(0f, source.width.toFloat())
        val srcBottom = ((cropRect.bottom - imageTop) / scale).coerceIn(0f, source.height.toFloat())

        val cropWidth = (srcRight - srcLeft).toInt().coerceAtLeast(1)
        val cropHeight = (srcBottom - srcTop).toInt().coerceAtLeast(1)

        val croppedBitmap = Bitmap.createBitmap(
            source,
            srcLeft.toInt(),
            srcTop.toInt(),
            cropWidth,
            cropHeight
        )

        // Save to internal app files
        val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
        val targetFile = File(coversDir, "home_cover.jpg")
        FileOutputStream(targetFile).use { out ->
            croppedBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }

        return targetFile
    } catch (e: Exception) {
        e.printStackTrace()
        return null
    }
}
