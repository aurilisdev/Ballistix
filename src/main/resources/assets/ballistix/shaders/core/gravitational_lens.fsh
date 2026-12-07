#version 150

// Point-mass gravitational lens, applied to a copy of the finished frame.
// Every pixel is an observed image position; the lens equation  beta = theta - E^2 / theta
// gives the position of the source it shows, so the outer image is stretched around the
// Einstein ring and a second, inverted image appears inside it.

uniform sampler2D Scene;
uniform sampler2D SceneDepth;

uniform vec4 Lens;    // xy: centre (uv), z: Einstein radius (uv, in screen heights), w: depth of the lens
uniform vec4 Params;  // x: strength 0..1, y: aspect ratio (width / height)
uniform float GameTime;
#moj_import <ballistix:lens_field.glsl>

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 aspect = vec2(Params.y, 1.0);
    vec2 offset = (texCoord - Lens.xy) * aspect;
    float r = length(offset);
    float einstein = Lens.z * Params.x;
    float reach = REACH * einstein;

    // Nothing is bent past the edge of the lens, and anything in front of the lens stays as it is.
    if (r >= reach || texture(SceneDepth, texCoord).r < Lens.w) {
        discard;
    }

    vec3 here = texture(Scene, texCoord).rgb;
    float window = 1.0 - smoothstep(1.6 * einstein, reach, r);

    // Each colour channel bends a little differently, which fringes the Einstein ring.
    vec3 colour;
    for (int channel = 0; channel < 3; channel++) {
        vec2 source = mirror(lensSource(Lens.xy, offset, aspect, r, einstein, window, channel));
        // A foreground object must not be dragged into the lens.
        bool behind = texture(SceneDepth, source).r >= Lens.w;
        colour[channel] = behind ? texture(Scene, source)[channel] : here[channel];
    }

    // The shadow of the singularity, with a thin photon ring at its edge and a faint glow at the Einstein ring.
    // Light that has been bent close to the core is dimmed.
    vec2 light = lensLight(r, einstein, window);
    colour = colour * light.x + RIM * light.y;

    fragColor = vec4(colour, 1.0);
}
