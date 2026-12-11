// Shared by the single-lens and multi-plane paths. Distances in screen heights.
const float REACH = 3.5;
// Radius of the black core. Must stay in step with GravitationalLens.SHADOW, which
// computes the orbiting-debris radius from the same figure via shadowRadius().
const float SHADOW = 0.36;
const vec3 RIM = vec3(1.0, 0.17, 0.19);

vec2 mirror(vec2 uv) {
    return 1.0 - abs(1.0 - mod(uv, 2.0));
}

vec2 lensSource(vec2 centre, vec2 offset, vec2 aspect, float r, float e, float window, int channel) {
    float theta = max(r, 0.02 * e);
    float twist = 0.55 * e * e / (r * r + e * e) * window
            * (1.0 + 0.12 * sin(game_time.x * 24000.0 * 0.07));
    vec2 dir = offset / max(r, 1e-5);
    float s = sin(twist), c = cos(twist);
    dir = vec2(c * dir.x - s * dir.y, s * dir.x + c * dir.y);
    float fringe = e * (1.0 + 0.035 * float(channel - 1));
    return centre + dir * (theta - fringe * fringe / theta * window) / aspect;
}

// x: fraction of background light transmitted; y: emitted ring light before tinting.
vec2 lensLight(float r, float e, float window) {
    float dim = mix(1.0, mix(0.4, 1.0, smoothstep(SHADOW * e, 1.1 * e, r)), window);
    float lit = smoothstep(SHADOW * 0.8 * e, SHADOW * e, r);
    float p = (r - SHADOW * e) / (0.045 * e), q = (r - e) / (0.07 * e);
    float photon = exp(-p * p), ring = exp(-q * q);
    return vec2(dim * lit, (photon * 0.9 + ring * 0.12) * window);
}