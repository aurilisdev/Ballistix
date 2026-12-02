#version 150

uniform sampler2D Scene;
uniform sampler2D SceneDepth;
uniform sampler2D LensData;
uniform int LensCount;
uniform float Aspect;
uniform float GameTime;
#moj_import <ballistix:lens_field.glsl>

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 aspect = vec2(Aspect, 1.0);
    int width = textureSize(LensData, 0).x;
    float terrain = texture(SceneDepth, texCoord).r;
    vec3 here = texture(Scene, texCoord).rgb;
    vec3 colour = here;
    bool touched = false;
    for (int ch = 0; ch < 3; ++ch) {
        vec2 offset = vec2(0.0), bend = vec2(0.0);
        float lastRange = 0.0, frontDepth = 0.0;
        float transmission = 1.0, localGlow = 0.0, escapedGlow = 0.0;
        for (int i = 0; i < LensCount; ++i) {
            ivec2 address = ivec2((2*i) % width, (2*i) / width);
            vec4 lens = texelFetch(LensData, address, 0);
            if (terrain < lens.w) continue;
            float range = texelFetch(LensData, address + ivec2(1, 0), 0).x;

            // A kick at distance D shifts a ray on plane R by (1 - D/R) times the kick.
            // At a shared plane neither lens moves the ray before the other evaluates it.
            float travel = (range - lastRange) / range;
            vec2 atPlane = offset + travel * (bend - offset);
            vec2 ray = texCoord + atPlane;
            vec2 relative = (ray - lens.xy) * aspect;
            float r = length(relative), e = lens.z;
            if (r >= REACH * e || texture(SceneDepth, mirror(ray)).r < lens.w) continue;
            touched = true;
            offset = atPlane;
            lastRange = range;
            frontDepth = max(frontDepth, lens.w);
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
            float bg = texture(SceneDepth, source).r >= frontDepth ? texture(Scene, source)[ch] : here[ch];
            colour[ch] = transmission * bg + RIM[ch] * (escapedGlow + localGlow);
        }
    }
    if (!touched) discard;
    fragColor = vec4(colour, 1.0);
}