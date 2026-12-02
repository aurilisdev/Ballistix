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

in vec2 texCoord;
out vec4 fragColor;

const float REACH = 3.5;        // influence radius, in Einstein radii
const float SHADOW = 0.36;      // radius of the dark core, in Einstein radii
const vec3 RIM = vec3(1.0, 0.17, 0.19); // colour of the photon ring and Einstein ring glow, in linear space

// Mirrors at the screen edge so pixels pulled in from outside don't smear.
vec2 mirror(vec2 uv) {
    return 1.0 - abs(1.0 - mod(uv, 2.0));
}

vec2 rotate(vec2 v, float angle) {
    float s = sin(angle), c = cos(angle);
    return vec2(c * v.x - s * v.y, s * v.x + c * v.y);
}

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
    vec2 dir = offset / max(r, 1e-5);
    float theta = max(r, 0.02 * einstein);
    float window = 1.0 - smoothstep(1.6 * einstein, reach, r);
    float ticks = GameTime * 24000.0;
    // Frame dragging: a slow, breathing twist that is strongest near the core.
    float twist = 0.55 * einstein * einstein / (r * r + einstein * einstein) * window
            * (1.0 + 0.12 * sin(ticks * 0.07));

    // Each colour channel bends a little differently, which fringes the Einstein ring.
    vec3 colour;
    for (int channel = 0; channel < 3; channel++) {
        float e = einstein * (1.0 + 0.035 * float(channel - 1));
        float beta = theta - e * e / theta * window;
        vec2 source = mirror(Lens.xy + rotate(dir, twist) * beta / aspect);
        // A foreground object must not be dragged into the lens.
        bool behind = texture(SceneDepth, source).r >= Lens.w;
        colour[channel] = behind ? texture(Scene, source)[channel] : here[channel];
    }

    // The shadow of the singularity, with a thin photon ring at its edge and a faint glow at the Einstein ring.
    // Light that has been bent close to the core is dimmed.
    colour *= mix(1.0, mix(0.4, 1.0, smoothstep(SHADOW * einstein, 1.1 * einstein, r)), window);
    float shadow = 1.0 - smoothstep(SHADOW * 0.8 * einstein, SHADOW * einstein, r);
    float photon = exp(-pow((r - SHADOW * einstein) / (0.045 * einstein), 2.0));
    float ring = exp(-pow((r - einstein) / (0.07 * einstein), 2.0));
    colour = mix(colour, vec3(0.0), shadow);
    colour += RIM * (photon * 0.9 + ring * 0.12) * window;

    fragColor = vec4(colour, 1.0);
}
