import re

with open("app/src/main/java/com/example/ui/components/LiquidGlass.kt", "r") as f:
    content = f.read()

# Add rememberGraphicsLayer and drawLayer imports if not present
if "import androidx.compose.ui.graphics.layer.rememberGraphicsLayer" not in content:
    content = content.replace("import androidx.compose.ui.graphics.layer.GraphicsLayer", 
        "import androidx.compose.ui.graphics.layer.GraphicsLayer\nimport androidx.compose.ui.graphics.layer.rememberGraphicsLayer\nimport androidx.compose.ui.graphics.layer.drawLayer")
        
if "import androidx.compose.ui.graphics.asComposeRenderEffect" not in content:
    content = content.replace("import androidx.compose.ui.graphics.layer.GraphicsLayer",
        "import androidx.compose.ui.graphics.layer.GraphicsLayer\nimport androidx.compose.ui.graphics.asComposeRenderEffect")

new_impl = """fun Modifier.liquidGlassBackground(
    isDark: Boolean,
    shape: Shape,
    accentColor: Color? = null,
    wobbleAmount: Float = 0f
): Modifier = composed {
    val bgLayer = LocalBackgroundLayer.current
    var globalPosition by remember { mutableStateOf(Offset.Zero) }
    val blurLayer = rememberGraphicsLayer()
    
    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(\"\"\"
                uniform shader content;
                uniform float2 size;
                uniform float wobble;
                
                half4 main(float2 fragCoord) {
                    float2 safeSize = max(size, float2(1.0, 1.0));
                    float2 uv = fragCoord / safeSize;
                    float2 center = float2(0.5, 0.5);
                    float2 diff = uv - center;
                    
                    // Aspect-corrected distance for lensing
                    float aspect = safeSize.x / safeSize.y;
                    float2 diffAspect = diff * float2(aspect, 1.0);
                    float dist = length(diffAspect);
                    
                    float k = -0.05; 
                    float ripple = wobble * 0.05 * sin(dist * 15.0);
                    float dynamicK = k + ripple;
                    
                    float2 sampleUV = uv + diff * (dynamicK * dist * dist);
                    sampleUV = clamp(sampleUV, float2(0.0, 0.0), float2(1.0, 1.0));
                    
                    return content.eval(sampleUV * safeSize);
                }
            \"\"\")
        } else null
    }

    val baseTint = accentColor ?: if (isDark) Color(0xFF1A1A1E) else Color(0xFFF3F3F5)
    val tintAlpha = if (accentColor != null) 0.35f else if (isDark) 0.55f else 0.45f
    
    val highlightTop = Color.White.copy(alpha = if (isDark) 0.15f else 0.4f)
    val highlightBottom = Color.White.copy(alpha = if (isDark) 0.05f else 0.1f)
    val edgeHighlight = Color.White.copy(alpha = if (isDark) 0.2f else 0.4f)
    val innerSpecular = Color.White.copy(alpha = if (isDark) 0.1f else 0.3f)

    this
        .onGloballyPositioned { coords ->
            globalPosition = coords.positionInRoot()
        }
        .graphicsLayer {
            this.shape = shape
            this.clip = true
            this.shadowElevation = 8.dp.toPx()
            this.ambientShadowColor = Color.Black.copy(alpha = 0.3f)
            this.spotShadowColor = Color.Black.copy(alpha = 0.5f)
        }
        .drawBehind {
            blurLayer.record {
                if (bgLayer != null) {
                    translate(-globalPosition.x, -globalPosition.y) {
                        drawLayer(bgLayer)
                    }
                }
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                var effect = RenderEffect.createBlurEffect(
                    32f, 32f, Shader.TileMode.MIRROR
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader != null) {
                    runtimeShader.setFloatUniform("size", maxOf(1f, size.width), maxOf(1f, size.height))
                    runtimeShader.setFloatUniform("wobble", wobbleAmount)
                    val shaderEffect = RenderEffect.createRuntimeShaderEffect(
                        runtimeShader, "content"
                    )
                    effect = RenderEffect.createChainEffect(shaderEffect, effect)
                }
                blurLayer.renderEffect = effect.asComposeRenderEffect()
            }
            
            drawLayer(blurLayer)

            // Tint
            drawRect(baseTint.copy(alpha = tintAlpha))

            // Specular Highlights & Optical Depth
            val cornerRad = minOf(size.width, size.height) / 2f
            
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(highlightTop, Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.5f
                ),
                size = size,
                cornerRadius = CornerRadius(cornerRad, cornerRad)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, highlightBottom),
                    startY = size.height * 0.5f,
                    endY = size.height
                ),
                size = size,
                cornerRadius = CornerRadius(cornerRad, cornerRad)
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(innerSpecular, Color.Transparent),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height * 0.5f)
                ),
                size = size,
                cornerRadius = CornerRadius(cornerRad, cornerRad)
            )
            drawRoundRect(
                color = edgeHighlight,
                size = size,
                cornerRadius = CornerRadius(cornerRad, cornerRad),
                style = Stroke(width = 1.dp.toPx())
            )
        }
}"""

content = re.sub(r'fun Modifier\.liquidGlassBackground.*?\}\s*\}', new_impl, content, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/components/LiquidGlass.kt", "w") as f:
    f.write(content)
