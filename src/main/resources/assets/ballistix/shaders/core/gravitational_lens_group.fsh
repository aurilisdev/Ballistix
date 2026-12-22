#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Scene;
uniform sampler2D SceneDepth;
uniform sampler2D LensData;

/*
 * 1.21.8: every non-sampler uniform is a std140 uniform block now, resolved by block name (see the
 * note in gravitational_lens.fsh). Each member is a vec4 so the offsets are unambiguous; the scalar
 * values live in .x and the remaining components are zero filled.
 */
layout(std140) uniform LensCount {
    vec4 lens_count; // .x: number of lens planes packed into LensData
};

layout(std140) uniform Aspect {
    vec4 aspect_ratio; // .x: width / height
};

layout(std140) uniform GameTime {
    vec4 game_time; // .x: level game time in ticks, drives the shimmer in lens_field.glsl
};
#include <ballistix:lens_field.glsl>

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

// One IEEE754 float per RGBA8 texel, least-significant byte in R. GLSL 150
// does not provide uintBitsToFloat, so reconstruct finite values arithmetically.
// Address each scalar separately: a five-texel lens may cross a texture row.
float lensFloat(int index, int width) {
    vec4 bytes = floor(texelFetch(LensData, ivec2(index % width, index / width), 0) * 255.0 + 0.5);
    float exponent = mod(bytes.a, 128.0) * 2.0 + floor(bytes.b / 128.0);
    float mantissa = bytes.r + bytes.g * 256.0 + mod(bytes.b, 128.0) * 65536.0;
    float sign = bytes.a >= 128.0 ? -1.0 : 1.0;
    if (exponent == 0.0) return sign * (mantissa / 8388608.0) * exp2(-126.0);
    return sign * (1.0 + mantissa / 8388608.0) * exp2(exponent - 127.0);
}

void main() {
    vec2 aspect = vec2(aspect_ratio.x, 1.0);
    int width = textureSize(LensData, 0).x;
    float terrain = texture(SceneDepth, texCoord).r;
    vec3 here = texture(Scene, texCoord).rgb;
    vec3 colour = here;
    bool touched = false;
    for (int ch = 0; ch < 3; ++ch) {
        vec2 offset = vec2(0.0), bend = vec2(0.0);
        float lastRange = 0.0, frontDepth = 1.0;
        float transmission = 1.0, localGlow = 0.0, escapedGlow = 0.0;
        for (int i = 0; i < int(lens_count.x); ++i) {
            int address = 5*i;
            vec4 lens = vec4(lensFloat(address, width), lensFloat(address + 1, width),
                             lensFloat(address + 2, width), lensFloat(address + 3, width));
            if (terrain > lens.w) continue;
            float range = lensFloat(address + 4, width);

            // A kick at distance D shifts a ray on plane R by (1 - D/R) times the kick.
            // At a shared plane neither lens moves the ray before the other evaluates it.
            float travel = (range - lastRange) / range;
            vec2 atPlane = offset + travel * (bend - offset);
            vec2 ray = texCoord + atPlane;
            vec2 relative = (ray - lens.xy) * aspect;
            float r = length(relative), e = lens.z;
            if (r >= REACH * e || texture(SceneDepth, mirror(ray)).r > lens.w) continue;
            touched = true;
            offset = atPlane;
            lastRange = range;
            // Reversed depth: the farthest contributing lens has the smallest depth.
            frontDepth = min(frontDepth, lens.w);
            float window = 1.0 - smoothstep(1.6 * e, REACH * e, r);
            bend += lensSource(lens.xy, relative, aspect, r, e, window, ch) - ray;

            // Rings on one plane add light, but each core blocks light from the others.
            // As planes separate, near-ring light gradually escapes the farther shadow.
            // At zero separation this composition is symmetric, even inside a core.
            vec2 light = lensLight(r, e, window);
            escapedGlow += travel * localGlow;
            localGlow = (1.0 - travel) * localGlow * light.x + transmission * light.y;
            transmission *= light.x;
        }
        if (lastRange > 0.0) {
            vec2 source = mirror(texCoord + bend);
            float bg = texture(SceneDepth, source).r <= frontDepth ? texture(Scene, source)[ch] : here[ch];
            colour[ch] = transmission * bg + RIM[ch] * (escapedGlow + localGlow);
        }
    }
    if (!touched) discard;
    fragColor = vec4(colour, 1.0);
}