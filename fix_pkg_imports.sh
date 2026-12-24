sed -i '1,4d' app/src/main/java/com/example/ui/PlayerViews.kt
sed -i '/package com.example.ui/a \import com.example.ui.components.Hicon\nimport com.example.ui.components.HiconButton\nimport androidx.compose.ui.res.painterResource\nimport com.example.R\nimport androidx.compose.ui.graphics.Color\nimport androidx.compose.ui.unit.dp' app/src/main/java/com/example/ui/PlayerViews.kt
