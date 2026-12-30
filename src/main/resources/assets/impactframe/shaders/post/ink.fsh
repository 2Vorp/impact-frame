#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D DepthSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

const bool INVERT = false;

float depthAt(vec2 uv) {
    return max(texture(DepthSampler, uv).r, 0.00001);
}

// 1.0 for upright things about as far away as what you are aiming at
float mob(vec2 uv, float aim) {
    float d = depthAt(uv);
    vec2 up = vec2(0.0, 1.0 / 270.0);
    // the floor changes depth from one row to the next, a mob's front doesn't
    float slope = min(abs(depthAt(uv + up) - d), abs(depthAt(uv - up) - d)) / d;
    float near = step(abs(aim / d - 1.0), 0.18);
    vec2 p = (uv - 0.5) * vec2(1.0, 1.3);
    return near * step(slope, 0.0055) * step(length(p), 0.55);
}

void main() {
    vec2 size = vec2(textureSize(DepthSampler, 0));
    vec2 px = size.y / 720.0 / size;
    float aim = depthAt(vec2(0.5));
    float d = depthAt(texCoord);
    float body = mob(texCoord, aim);
    float rim = 0.0;
    float halo = 0.0;
    float line = 0.0;

    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.785398;
        vec2 o = vec2(cos(a), sin(a)) * px;
        rim = max(rim, abs(mob(texCoord + o * 4.0, aim) - body));
        halo = max(halo, mob(texCoord + o * 11.0, aim));
        float n = depthAt(texCoord + o * 1.5);
        line = max(line, step(0.07, abs(n - d) / max(n, d)));
    }

    // white paper, thin scenery lines, black mob with a double outline
    float ink = max(body, line);
    ink = max(ink, halo * (1.0 - body));
    ink = mix(ink, 0.0, rim);
    float v = 1.0 - ink;
    if (INVERT) v = 1.0 - v;
    fragColor = vec4(vec3(v), 1.0);
}
