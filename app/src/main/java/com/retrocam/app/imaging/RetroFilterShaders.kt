package com.retrocam.app.imaging

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import com.retrocam.app.model.RetroFilter

/**
 * Single source of truth for all AGSL retro filters.
 * Every shader uses `uniform shader contents;` and `uniform float2 resolution;`
 * with resolution-normalized coordinates so live CameraX preview and full-resolution
 * exported JPEGs produce matching visual results.
 */
object RetroFilterShaders {
    const val UNIFORM_CONTENTS = "contents"
    const val UNIFORM_RESOLUTION = "resolution"

    fun shaderSourceFor(filter: RetroFilter): String? = when (filter) {
        RetroFilter.NONE -> null
        RetroFilter.GARAKEI -> GARAKEI_AGSL
        RetroFilter.FILM -> FILM_AGSL
        RetroFilter.RETRO_WARM -> RETRO_WARM_AGSL
        RetroFilter.TOY_CAMERA -> TOY_CAMERA_AGSL
        RetroFilter.DISPOSABLE -> DISPOSABLE_AGSL
    }

    fun createRuntimeShader(
        filter: RetroFilter,
        width: Int,
        height: Int
    ): RuntimeShader? {
        if (width <= 0 || height <= 0) return null
        val source = shaderSourceFor(filter) ?: return null
        return RuntimeShader(source).apply {
            setFloatUniform(UNIFORM_RESOLUTION, width.toFloat(), height.toFloat())
        }
    }

    fun createComposeRenderEffect(
        filter: RetroFilter,
        width: Int,
        height: Int
    ): ComposeRenderEffect? {
        val shader = createRuntimeShader(filter, width, height) ?: return null
        return RenderEffect.createRuntimeShaderEffect(shader, UNIFORM_CONTENTS)
            .asComposeRenderEffect()
    }

    // 1. ガラケー風: 低解像度化（最大長辺640px相当）して拡大、シャープネス強め、色階調を粗く
    private const val GARAKEI_AGSL = """
        uniform shader contents;
        uniform float2 resolution;

        float3 sampleClamped(float2 coord) {
            float2 safe = clamp(coord, float2(0.5), resolution - float2(0.5));
            return contents.eval(safe).rgb;
        }

        float3 sampleCell(float2 cellIdx, float2 cellSize) {
            float2 center = (cellIdx + 0.5) * cellSize;
            return sampleClamped(center);
        }

        half4 main(float2 fragCoord) {
            float maxDim = max(resolution.x, resolution.y);
            float scale = min(1.0, 640.0 / max(maxDim, 1.0));
            float2 gridSize = max(resolution * scale, float2(1.0));
            float2 cellSize = resolution / gridSize;
            float2 cellIdx = floor(fragCoord / cellSize);

            float3 c = sampleCell(cellIdx, cellSize);
            float3 n = sampleCell(cellIdx + float2(0.0, -1.0), cellSize);
            float3 s = sampleCell(cellIdx + float2(0.0,  1.0), cellSize);
            float3 e = sampleCell(cellIdx + float2( 1.0, 0.0), cellSize);
            float3 w = sampleCell(cellIdx + float2(-1.0, 0.0), cellSize);

            // Strong sharpening on the virtual 640px grid
            float3 laplacian = 4.0 * c - (n + s + e + w);
            float3 rgb = c + laplacian * 0.72;

            // Classic feature-phone CCD contrast & slight greenish-cool highlight tint
            rgb = (rgb - 0.5) * 1.12 + 0.5;
            rgb *= float3(0.99, 1.02, 0.96);
            rgb = clamp(rgb, 0.0, 1.0);

            // Coarse color gradation (posterized ~18-20 steps per channel)
            float levels = 18.0;
            rgb = floor(rgb * levels + 0.5) / levels;

            return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
        }
    """

    // 2. フィルム風: 黒レベル持ち上げ、コントラスト低下、粒子ノイズ
    private const val FILM_AGSL = """
        uniform shader contents;
        uniform float2 resolution;

        float hash12(float2 p) {
            float3 p3 = fract(p.xyx * 0.1031);
            p3 += float3(dot(p3, p3.yzx + float3(33.33)));
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            float2 safe = clamp(fragCoord, float2(0.5), resolution - float2(0.5));
            float3 rgb = contents.eval(safe).rgb;

            // Reduced contrast & lifted blacks (faded matte shadows)
            rgb = (rgb - 0.5) * 0.78 + 0.5;
            rgb = rgb * 0.85 + float3(0.082, 0.078, 0.072);

            // Soft organic film saturation & subtle warm midtone balance
            float luma = dot(rgb, float3(0.299, 0.587, 0.114));
            rgb = mix(float3(luma), rgb, 0.90);
            rgb *= float3(1.02, 1.00, 0.97);

            // Resolution-normalized silver-halide film grain
            float maxDim = max(resolution.x, resolution.y);
            float2 grainCell = floor((fragCoord / max(maxDim, 1.0)) * 880.0);
            float grain = (hash12(grainCell) + hash12(grainCell + float2(17.3, 31.7)) - 1.0);
            float grainWeight = mix(0.085, 0.045, clamp(luma, 0.0, 1.0));
            rgb += float3(grain * grainWeight);

            return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
        }
    """

    // 3. レトロ暖色: 赤/黄強調、青低下、彩度10〜20%抑制、ヴィネット
    private const val RETRO_WARM_AGSL = """
        uniform shader contents;
        uniform float2 resolution;

        half4 main(float2 fragCoord) {
            float2 safe = clamp(fragCoord, float2(0.5), resolution - float2(0.5));
            float3 rgb = contents.eval(safe).rgb;

            // Boost red & yellow warmth, reduce blue channel
            rgb = float3(
                rgb.r * 1.13 + 0.028,
                rgb.g * 1.05 + 0.015,
                rgb.b * 0.78 + 0.012
            );
            rgb = clamp(rgb, 0.0, 1.0);

            // Suppress saturation by 15% (within 10-20% range)
            float luma = dot(rgb, float3(0.299, 0.587, 0.114));
            rgb = mix(float3(luma), rgb, 0.85);

            // Smooth warm-retro radial vignette
            float2 centered = (fragCoord / max(resolution, float2(1.0)) - 0.5) * 2.0;
            float dist2 = dot(centered, centered);
            float vignette = clamp(1.0 - dist2 * 0.26, 0.48, 1.0);
            rgb *= vignette;

            return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
        }
    """

    // 4. トイカメラ風: 強いヴィネット、周辺の色ずれ（色収差）、中心だけシャープ
    private const val TOY_CAMERA_AGSL = """
        uniform shader contents;
        uniform float2 resolution;

        float3 sampleClamped(float2 coord) {
            float2 safe = clamp(coord, float2(0.5), resolution - float2(0.5));
            return contents.eval(safe).rgb;
        }

        half4 main(float2 fragCoord) {
            float2 res = max(resolution, float2(1.0));
            float minDim = min(res.x, res.y);
            float2 uv = fragCoord / res;
            float2 d = uv - 0.5;
            float aspect = res.x / res.y;
            float2 dAspect = float2(d.x * aspect, d.y);
            float r = length(dAspect) * 1.45;

            // Smooth ramp: 0 at center (sharp), 1 near corners (blurred + chromatic aberration)
            float edgeFactor = smoothstep(0.20, 1.15, r);

            // Chromatic aberration offsets increase toward edges (R outward, B inward)
            float2 caShift = d * (edgeFactor * minDim * 0.018);

            // Edge radial softness via 8-tap ring average scaled by edgeFactor
            float blurRadius = edgeFactor * minDim * 0.0085;
            float2 o1 = float2( blurRadius,  0.0);
            float2 o2 = float2(-blurRadius,  0.0);
            float2 o3 = float2( 0.0,  blurRadius);
            float2 o4 = float2( 0.0, -blurRadius);
            float diag = blurRadius * 0.7071;
            float2 o5 = float2( diag,  diag);
            float2 o6 = float2(-diag,  diag);
            float2 o7 = float2( diag, -diag);
            float2 o8 = float2(-diag, -diag);

            float2 rPos = fragCoord + caShift;
            float2 gPos = fragCoord;
            float2 bPos = fragCoord - caShift;

            float rBlur = (
                sampleClamped(rPos).r * 2.0 +
                sampleClamped(rPos + o1).r + sampleClamped(rPos + o2).r +
                sampleClamped(rPos + o3).r + sampleClamped(rPos + o4).r +
                sampleClamped(rPos + o5).r + sampleClamped(rPos + o6).r +
                sampleClamped(rPos + o7).r + sampleClamped(rPos + o8).r
            ) / 10.0;

            float gBlur = (
                sampleClamped(gPos).g * 2.0 +
                sampleClamped(gPos + o1).g + sampleClamped(gPos + o2).g +
                sampleClamped(gPos + o3).g + sampleClamped(gPos + o4).g +
                sampleClamped(gPos + o5).g + sampleClamped(gPos + o6).g +
                sampleClamped(gPos + o7).g + sampleClamped(gPos + o8).g
            ) / 10.0;

            float bBlur = (
                sampleClamped(bPos).b * 2.0 +
                sampleClamped(bPos + o1).b + sampleClamped(bPos + o2).b +
                sampleClamped(bPos + o3).b + sampleClamped(bPos + o4).b +
                sampleClamped(bPos + o5).b + sampleClamped(bPos + o6).b +
                sampleClamped(bPos + o7).b + sampleClamped(bPos + o8).b
            ) / 10.0;

            float3 edgeSample = float3(rBlur, gBlur, bBlur);

            // Subtle crisp sharpening in the center zone
            float sharpStep = max(1.0, minDim * 0.0018);
            float3 center = sampleClamped(fragCoord);
            float3 neighbors = (
                sampleClamped(fragCoord + float2( sharpStep, 0.0)) +
                sampleClamped(fragCoord + float2(-sharpStep, 0.0)) +
                sampleClamped(fragCoord + float2(0.0,  sharpStep)) +
                sampleClamped(fragCoord + float2(0.0, -sharpStep))
            ) * 0.25;
            float3 centerSharp = center + (center - neighbors) * 0.55;

            float3 rgb = mix(centerSharp, edgeSample, edgeFactor);

            // Toy lens contrast & slight lomo color character
            rgb = (rgb - 0.5) * 1.12 + 0.5;
            rgb *= float3(1.03, 0.99, 1.02);
            rgb = clamp(rgb, 0.0, 1.0);

            // Strong toy-camera vignette
            float vigCurve = pow(clamp(1.0 - r * r * 0.56, 0.0, 1.0), 1.45);
            float vignette = mix(0.14, 1.0, vigCurve);
            rgb *= vignette;

            return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
        }
    """

    // 5. 写ルンです風: 青み、強いコントラスト、周辺減光
    private const val DISPOSABLE_AGSL = """
        uniform shader contents;
        uniform float2 resolution;

        float hash12(float2 p) {
            float3 p3 = fract(p.xyx * 0.1031);
            p3 += float3(dot(p3, p3.yzx + float3(33.33)));
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            float2 res = max(resolution, float2(1.0));
            float2 safe = clamp(fragCoord, float2(0.5), res - float2(0.5));
            float3 orig = contents.eval(safe).rgb;

            // Strong punchy S-curve contrast
            float3 sCurve = smoothstep(float3(0.04), float3(0.96), orig);
            float3 rgb = mix(orig, sCurve, 0.72);
            rgb = (rgb - 0.5) * 1.24 + 0.5;
            rgb = clamp(rgb, 0.0, 1.0);

            // Iconic disposable-camera cool cyan/blue cast (especially in shadows & midtones)
            rgb = float3(
                rgb.r * 0.89,
                rgb.g * 1.02 + 0.014,
                rgb.b * 1.16 + 0.036
            );
            rgb += (1.0 - clamp(rgb, 0.0, 1.0)) * float3(0.0, 0.022, 0.052);
            rgb = clamp(rgb, 0.0, 1.0);

            // Noticeable peripheral light falloff
            float2 centered = (fragCoord / res - 0.5) * 2.0;
            float dist2 = dot(centered, centered);
            float vignette = clamp(1.0 - dist2 * 0.36, 0.38, 1.0);
            rgb *= vignette;

            // Subtle ISO 400 disposable film texture
            float maxDim = max(res.x, res.y);
            float2 grainCell = floor((fragCoord / maxDim) * 960.0);
            float grain = (hash12(grainCell) - 0.5) * 0.045;
            rgb += float3(grain);

            return half4(half3(clamp(rgb, 0.0, 1.0)), 1.0);
        }
    """
}
