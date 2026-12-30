#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

const bool INVERT = false;

float depthAt(vec2 uv) {
    return max(texture(DepthSampler, uv).r, 0.00001);
}

// 1.0 if this pixel is about as far away as what you are aiming at
float mob(vec2 uv, float aim) {
    float near = step(abs(aim / depthAt(uv) - 1.0), 0.22);
    vec2 p = (uv - 0.5) * vec2(1.0, 1.4);
    return near * step(length(p), 0.55);
}

float hash(float n) {
    return fract(sin(n) * 43758.5453);
}

// broken, uneven brush strokes running at the given angle
float strokes(vec2 pos, float angle) {
    vec2 dir = vec2(cos(angle), sin(angle));
    float across = dot(pos, vec2(-dir.y, dir.x)) / 7.0;
    float lane = floor(across);
    float along = dot(pos, dir) / (30.0 + 50.0 * hash(lane)) + hash(lane + 7.0);
    float width = 0.55 * (1.0 - abs(fract(along) * 2.0 - 1.0)) + 0.15;
    return step(abs(fract(across) - 0.5), width * step(0.2, hash(lane + floor(along) * 13.0)));
}

void main() {
    vec2 px = 3.0 / vec2(textureSize(DepthSampler, 0));
    float aim = depthAt(vec2(0.5));
    float d = depthAt(texCoord);
    float body = mob(texCoord, aim);
    float outline = 0.0;
    float detail = 0.0;

    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.785398;
        vec2 o = vec2(cos(a), sin(a)) * px;
        outline = max(outline, abs(mob(texCoord + o * 2.0, aim) - body));
        float n = depthAt(texCoord + o);
        detail = max(detail, step(0.06, abs(n - d) / max(n, d)));
    }

    vec2 pos = gl_FragCoord.xy;
    float light = dot(texture(InSampler, texCoord).rgb, vec3(0.299, 0.587, 0.114));
    float hatch = strokes(pos, 0.9);
    float cross = strokes(pos, -0.5);

    // shading: darker areas of the game get more strokes
    float ink = 0.0;
    if (light < 0.55) ink = hatch;
    if (light < 0.35) ink = max(hatch, cross);
    if (light < 0.15) ink = 1.0;
    // the mob gets heavier shading than the background
    if (body > 0.5) ink = max(ink, light < 0.45 ? 1.0 : hatch * step(light, 0.75));

    // rough, shaky outlines
    float rough = strokes(pos, 0.2);
    ink = max(ink, detail * max(rough, hatch));
    ink = max(ink, outline);

    if (INVERT) ink = 1.0 - ink;
    vec3 paper = vec3(0.98, 0.95, 0.89);
    vec3 dark = vec3(0.12, 0.02, 0.01);
    fragColor = vec4(mix(paper, dark, ink), 1.0);
}
