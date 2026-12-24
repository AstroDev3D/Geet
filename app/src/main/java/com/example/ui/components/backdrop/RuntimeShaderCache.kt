package com.example.ui.components.backdrop

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Caches compiled AGSL [RuntimeShader] instances by shader key/source so per-frame
 * glass draws only update uniforms instead of recompiling SkSL/AGSL programs.
 */
class RuntimeShaderCache {
    private val cache = HashMap<String, Any>()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun obtainRuntimeShader(key: String, shaderSource: String): RuntimeShader {
        val existing = cache[key] as? RuntimeShader
        if (existing != null) return existing
        val compiled = RuntimeShader(shaderSource)
        cache[key] = compiled
        return compiled
    }

    fun clear() {
        cache.clear()
    }
}

/**
 * AGSL shader sources for BeatWave's Liquid Glass refraction pass (API 33+).
 *
 * Computes a signed-distance field to the rounded-rectangle glass pill, derives the
 * curved bezel normal inside [refractionHeight], bends backdrop sample coordinates
 * inward by [refractionAmount], and optionally applies dome depth shading and subtle
 * RGB chromatic dispersion along the glass rim.
 */
internal object LiquidGlassShaders {
    const val KEY_ROUNDED_RECT_LENS = "beatwave_rounded_rect_lens_v1"

    val ROUNDED_RECT_LENS_AGSL: String = """
        uniform shader content;
        uniform float2 size;
        uniform float4 cornerRadii;
        uniform float refractionHeight;
        uniform float refractionAmount;
        uniform float depthEffect;
        uniform float chromaticAberration;

        float sdRoundedBox(float2 p, float2 b, float4 r) {
            float2 rr = (p.x > 0.0) ? r.xy : r.zw;
            float rad = (p.y > 0.0) ? rr.x : rr.y;
            float2 q = abs(p) - b + rad;
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;
        }

        float2 boxNormal(float2 p, float2 b, float4 r) {
            const float eps = 1.0;
            float dx = sdRoundedBox(p + float2(eps, 0.0), b, r) - sdRoundedBox(p - float2(eps, 0.0), b, r);
            float dy = sdRoundedBox(p + float2(0.0, eps), b, r) - sdRoundedBox(p - float2(0.0, eps), b, r);
            float2 n = float2(dx, dy);
            float len = length(n);
            return (len > 0.0001) ? (n / len) : float2(0.0, 0.0);
        }

        half4 main(float2 coord) {
            float2 halfSize = max(size * 0.5, float2(1.0, 1.0));
            float2 p = coord - halfSize;

            // cornerRadii packed as (bottomRight, topRight, bottomLeft, topLeft)
            float maxR = min(halfSize.x, halfSize.y);
            float4 r = clamp(cornerRadii, float4(0.0), float4(maxR));

            float dist = sdRoundedBox(p, halfSize, r);
            if (dist > 0.5) {
                return content.eval(clamp(coord, float2(0.0), size - float2(1.0)));
            }

            float rimDepth = max(-dist, 0.0);
            float h = max(refractionHeight, 1.0);
            float edgeT = clamp(1.0 - (rimDepth / h), 0.0, 1.0);

            // Smooth curved glass meniscus profile (strongest near the perimeter, flat in center)
            float bend = edgeT * edgeT * (3.0 - 2.0 * edgeT);
            float2 normal = boxNormal(p, halfSize, r);

            // Slight dome magnification across the surface when depthEffect is enabled
            float2 centerPull = (depthEffect > 0.5) ? (-p * (0.018 * (1.0 - edgeT))) : float2(0.0);
            float2 disp = -normal * (bend * refractionAmount * 0.65) + centerPull;

            float2 maxCoord = max(size - float2(1.0), float2(1.0));
            float2 baseSample = clamp(coord + disp, float2(0.0), maxCoord);

            half4 color;
            if (chromaticAberration > 0.5 && edgeT > 0.02) {
                float2 caShift = normal * (bend * max(refractionAmount * 0.08, 0.75));
                half rChan = content.eval(clamp(baseSample + caShift, float2(0.0), maxCoord)).r;
                half4 gSample = content.eval(baseSample);
                half bChan = content.eval(clamp(baseSample - caShift, float2(0.0), maxCoord)).b;
                color = half4(rChan, gSample.g, bChan, gSample.a);
            } else {
                color = content.eval(baseSample);
            }

            // Subtle internal glass sheen along the curved rim when depthEffect is active
            if (depthEffect > 0.5) {
                float topLight = clamp(-normal.y * 0.5 + 0.5, 0.0, 1.0);
                float rimSheen = bend * (0.045 + 0.045 * topLight);
                color.rgb = clamp(color.rgb + half3(rimSheen), half3(0.0), half3(1.0));
            }

            return color;
        }
    """.trimIndent()
}
