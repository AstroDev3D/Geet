with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    if line.startswith("import ") or line.startswith("package "): continue
    new_lines.append(line)

final_content = "package com.example.ui\n" + \
    "import android.media.AudioManager\n" + \
    "import android.content.Context\n" + \
    "import androidx.compose.animation.core.animateFloatAsState\n" + \
    "import androidx.compose.animation.core.tween\n" + \
    "import androidx.compose.foundation.background\n" + \
    "import androidx.compose.foundation.clickable\n" + \
    "import androidx.compose.foundation.interaction.MutableInteractionSource\n" + \
    "import androidx.compose.foundation.interaction.collectIsPressedAsState\n" + \
    "import androidx.compose.foundation.layout.*\n" + \
    "import androidx.compose.foundation.rememberScrollState\n" + \
    "import androidx.compose.foundation.shape.CircleShape\n" + \
    "import androidx.compose.foundation.shape.RoundedCornerShape\n" + \
    "import androidx.compose.foundation.verticalScroll\n" + \
    "import androidx.compose.material.icons.Icons\n" + \
    "import androidx.compose.material.icons.filled.*\n" + \
    "import androidx.compose.material3.*\n" + \
    "import androidx.compose.runtime.*\n" + \
    "import androidx.compose.ui.Alignment\n" + \
    "import androidx.compose.ui.Modifier\n" + \
    "import androidx.compose.ui.draw.clip\n" + \
    "import androidx.compose.ui.draw.scale\n" + \
    "import androidx.compose.ui.graphics.Color\n" + \
    "import androidx.compose.ui.graphics.toArgb\n" + \
    "import androidx.compose.ui.layout.ContentScale\n" + \
    "import androidx.compose.ui.text.font.FontWeight\n" + \
    "import androidx.compose.ui.text.style.TextOverflow\n" + \
    "import androidx.compose.ui.unit.dp\n" + \
    "import androidx.compose.ui.unit.sp\n" + \
    "import androidx.core.graphics.ColorUtils\n" + \
    "import androidx.lifecycle.compose.collectAsStateWithLifecycle\n" + \
    "import coil.compose.AsyncImage\n" + \
    "".join(new_lines)

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(final_content)


with open('app/src/main/java/com/example/ui/MiniPlayer.kt', 'r') as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    if line.startswith("import ") or line.startswith("package "): continue
    new_lines.append(line)

final_content = "package com.example.ui\n" + \
    "import androidx.compose.foundation.background\n" + \
    "import androidx.compose.foundation.clickable\n" + \
    "import androidx.compose.foundation.gestures.detectHorizontalDragGestures\n" + \
    "import androidx.compose.foundation.layout.*\n" + \
    "import androidx.compose.foundation.shape.CircleShape\n" + \
    "import androidx.compose.foundation.shape.RoundedCornerShape\n" + \
    "import androidx.compose.material.icons.Icons\n" + \
    "import androidx.compose.material.icons.filled.*\n" + \
    "import androidx.compose.material3.*\n" + \
    "import androidx.compose.runtime.*\n" + \
    "import androidx.compose.ui.Alignment\n" + \
    "import androidx.compose.ui.Modifier\n" + \
    "import androidx.compose.ui.draw.clip\n" + \
    "import androidx.compose.ui.graphics.Color\n" + \
    "import androidx.compose.ui.input.pointer.pointerInput\n" + \
    "import androidx.compose.ui.layout.ContentScale\n" + \
    "import androidx.compose.ui.platform.LocalView\n" + \
    "import androidx.compose.ui.text.font.FontWeight\n" + \
    "import androidx.compose.ui.text.style.TextOverflow\n" + \
    "import androidx.compose.ui.unit.IntOffset\n" + \
    "import androidx.compose.ui.unit.dp\n" + \
    "import androidx.compose.ui.unit.sp\n" + \
    "import androidx.lifecycle.compose.collectAsStateWithLifecycle\n" + \
    "import coil.compose.AsyncImage\n" + \
    "import kotlin.math.roundToInt\n" + \
    "".join(new_lines)

with open('app/src/main/java/com/example/ui/MiniPlayer.kt', 'w') as f:
    f.write(final_content)

