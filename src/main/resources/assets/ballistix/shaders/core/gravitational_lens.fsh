#version 330
#extension GL_ARB_separate_shader_objects : require

// Point-mass gravitational lens, applied to a copy of the finished frame.
// Every pixel is an observed image position; the lens equation  beta = theta - E^2 / theta
// gives the position of the source it shows, so the outer image is stretched around the
// Einstein ring and a second, inverted image appears inside it.

uniform sampler2D Scene;
uniform sampler2D SceneDepth;

/*
 * 1.21.8: blaze3d no longer has typed scalar uniforms - UniformType is only UNIFORM_BUFFER and
 * TEXEL_BUFFER, and GlProgram.setupUniforms resolves each pipeline uniform by GLSL block name with
 * glGetUniformBlockIndex before binding it via glBindBufferRange. Every non-sampler uniform is now a
 * std140 uniform block whose name must match the name given to RenderPipeline.Builder.withUniform.
 * Each member is a vec4 so the std140 offsets are unambiguous; unused components are zero filled.
 */
layout(std140) uniform Lens {
    vec4 lens; // xy: centre (uv), z: Einstein radius (uv, in screen heights), w: depth of the lens
};

layout(std140) uniform Params {
    vec4 params; // x: strength 0..1, y: aspect ratio (width / height)
};

layout(std140) uniform GameTime {
    vec4 game_time; // .x: level game time in ticks, drives the shimmer in lens_field.glsl
};
#include <ballistix:lens_field.glsl>

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 aspect = vec2(params.y, 1.0);
    vec2 offset = (texCoord - lens.xy) * aspect;
    float r = length(offset);
    float einstein = lens.z * params.x;
    float reach = REACH * einstein;

    // Nothing is bent past the edge of the lens, and anything in front of the lens stays as it is.
    if (r >= reach || texture(SceneDepth, texCoord).r > lens.w) {
        discard;
    }

    vec3 here = texture(Scene, texCoord).rgb;
    float window = 1.0 - smoothstep(1.6 * einstein, reach, r);

    // Each colour channel bends a little differently, which fringes the Einstein ring.
    vec3 colour;
    for (int channel = 0; channel < 3; channel++) {
        vec2 source = mirror(lensSource(lens.xy, offset, aspect, r, einstein, window, channel));
        // A foreground object must not be dragged into the lens.
        bool behind = texture(SceneDepth, source).r <= lens.w;
        colour[channel] = behind ? texture(Scene, source)[channel] : here[channel];
    }

    // The shadow of the singularity, with a thin photon ring at its edge and a faint glow at the Einstein ring.
    // Light that has been bent close to the core is dimmed.
    vec2 light = lensLight(r, einstein, window);
    colour = colour * light.x + RIM * light.y;

    fragColor = vec4(colour, 1.0);
}
