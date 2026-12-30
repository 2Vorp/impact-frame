#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D DepthSampler;
uniform sampler2D MaskSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float depthAt(vec2 uv) {
    return max(texture(DepthSampler, uv).r, 0.00001);
}

const float SIZE = 0.0;

void main() {
    vec2 full = vec2(textureSize(DepthSampler, 0));
    vec2 px = full.y / 720.0 / full;
    float d = depthAt(texCoord);
    float body = texture(MaskSampler, texCoord).r;
    float rim = 0.0;
    float halo = 0.0;
    float line = 0.0;

    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.785398;
        vec2 dir = vec2(cos(a), sin(a)) * px;
        rim = max(rim, abs(texture(MaskSampler, texCoord + dir * SIZE).r - body));
        halo = max(halo, texture(MaskSampler, texCoord + dir * SIZE * 2.5).r);
        float n = depthAt(texCoord + dir * 1.5);
        line = max(line, step(0.07, abs(n - d) / max(n, d)));
    }

    float amount = max(max(body, line), halo);
    amount = mix(amount, 0.0, rim);
    fragColor = vec4(mix(vec3(0.85, 0.04, 0.06), vec3(0.00, 0.00, 0.00), amount), 1.0);
}
