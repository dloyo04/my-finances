package com.myfinances.android.catalog

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush

/**
 * A procedural fractal-noise background — the third option next to the mesh and
 * the gradient, and the only one that is not built from interpolation.
 *
 * WHY NOISE RATHER THAN MORE STOPS: a mesh and a gradient both blend between a
 * handful of colors, so every pixel is a weighted average of its neighbours.
 * That is what makes them read as "designed" — the eye finds the centers. Value
 * noise summed over octaves (fBm) has structure at several scales at once, which
 * is how paper, stone and cloud are structured, so it reads as material instead
 * of as a shape.
 *
 * It also matters for the glass. `lens()` refracts whatever is behind it, and a
 * smooth blend has almost no high-frequency detail to bend — which is why the
 * "Plano" option makes the glass nearly vanish. Noise gives the lens detail at
 * every scale, so the refraction band has something to show at any position on
 * screen rather than only where a mesh blob happens to sit.
 *
 * Android-only and deliberately parked in the catalog rather than
 * `:core:designsystem`: AGSL is a platform API, and promoting this would mean
 * owning a Skia/iOS equivalent. It stays an exploration until the direction is
 * chosen.
 *
 * Requires API 33 for [RuntimeShader]; [organicNoise] falls back to no drawing
 * below that, leaving the flat theme background the caller already painted.
 */
private const val ORGANIC_NOISE_SHADER = """
uniform float2 size;
uniform half3 base;
uniform half3 tintA;
uniform half3 tintB;
uniform float intensity;

// Value noise: hash the integer lattice, then smoothstep between corners.
// Cheaper than gradient noise and indistinguishable once summed over octaves.
float hash(float2 p) {
    return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123);
}

float valueNoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float a = hash(i);
    float b = hash(i + float2(1.0, 0.0));
    float c = hash(i + float2(0.0, 1.0));
    float d = hash(i + float2(1.0, 1.0));
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

// Five octaves: enough for the large shapes AND the fine grain that the lens
// picks up. Fewer looks like a blurry mesh; more costs fill rate for detail
// below one pixel.
float fbm(float2 p) {
    float total = 0.0;
    float amplitude = 0.5;
    for (int octave = 0; octave < 5; octave++) {
        total += amplitude * valueNoise(p);
        p *= 2.0;
        amplitude *= 0.5;
    }
    return total;
}

half4 main(float2 coord) {
    float2 uv = coord / size;
    // Aspect-correct so the grain is not stretched on a tall phone screen.
    uv.y *= size.y / size.x;

    // 3.2 rather than 2.5: at the lower frequency the field varied so slowly
    // across the screen that it was nearly imperceptible even at a measurable
    // colour deviation — RGB distance alone is NOT a visibility metric for a
    // background, because the eye reads a change over a short span far more
    // readily than the same change spread over the whole screen. Raising the
    // frequency buys visibility without raising amplitude, and it also gives
    // `lens()` more structure per unit area to refract.
    float2 p = uv * 3.2;

    // Domain warping, in Inigo Quilez's canonical single-warp form
    // (iquilezles.org/articles/warp): build the offset from TWO fbm samples
    // taken at DECORRELATED positions, then evaluate fbm at the displaced
    // point — `fbm(p + k*q)`.
    //
    // The arbitrary-looking (5.2, 1.3) is the whole point. Reusing one scalar
    // for both components of the offset displaces every pixel along the same
    // diagonal, which reads as streaking rather than swirl; sampling the field
    // a second time somewhere unrelated decorrelates x from y and is what
    // produces the organic flow.
    float2 q = float2(fbm(p), fbm(p + float2(5.2, 1.3)));
    float2 warpedPoint = p + 2.2 * q;
    float warped = fbm(warpedPoint);

    // A second, finer pass over the SAME warped domain supplies the
    // high-frequency grain the lens refracts, without a second warp (which at
    // background scale mostly costs fill rate).
    float grain = fbm(warpedPoint * 3.0);

    // CENTERED, NOT ACCUMULATED. fbm returns roughly 0..1, and mixing on that
    // directly drives the color all the way to the tint — the base stops being
    // the dominant tone and the background starts competing with the content.
    // Subtracting the midpoint makes the field signed, so it modulates AROUND
    // the theme background: half the screen leans a touch warm, half a touch
    // cool, and the base is what the eye still reads.
    float lowSigned = warped - 0.5;
    float grainSigned = grain - 0.5;

    // The base unit of restraint. `intensity` scales it, and the caller sets
    // that PER THEME (see the catalog): a near-black canvas needs more push than
    // a near-white one, because these signed offsets travel toward tints that
    // sit far from a dark base and barely register against a light one.
    //
    // Legibility is not the binding constraint here: even at double intensity
    // the worst point still measures 10.1:1 for body text, far above the 4.5:1
    // Apple's Liquid Glass guidance asks for over a busy backdrop. What limits
    // the amplitude is elegance, so it is capped for that instead.
    half3 color = base
        + (tintA - base) * half(lowSigned * 0.16 * intensity)
        + (tintB - base) * half(grainSigned * 0.05 * intensity);

    return half4(clamp(color, half3(0.0), half3(1.0)), 1.0);
}
"""

/**
 * Paints [ORGANIC_NOISE_SHADER] behind the content, blending [base] toward the
 * two accent colors. [intensity] scales how far the tints travel from [base] —
 * the same knob the mesh options expose.
 */
fun Modifier.organicNoise(
    base: Color,
    tintA: Color,
    tintB: Color,
    intensity: Float = 1f,
): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return this
    return drawWithCache {
        val shader = RuntimeShader(ORGANIC_NOISE_SHADER)
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("base", base.red, base.green, base.blue)
        shader.setFloatUniform("tintA", tintA.red, tintA.green, tintA.blue)
        shader.setFloatUniform("tintB", tintB.red, tintB.green, tintB.blue)
        shader.setFloatUniform("intensity", intensity)
        val brush = ShaderBrush(shader)
        onDrawBehind { drawRect(brush) }
    }
}
