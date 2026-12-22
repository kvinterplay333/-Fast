#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D InSampler;
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

vec3 tap(vec2 uv) {
    vec3 rgb = texture(InSampler, clamp(uv, 0.0, 1.0)).rgb;
    float brightness = dot(rgb, vec3(0.2126, 0.7152, 0.0722));
    return rgb * smoothstep(0.64, 0.98, brightness);
}

void main() {
    vec2 stepUV = vec2(1.0, 0.0) / vec2(textureSize(InSampler, 0));
    // Symmetric Gaussian, adjacent taps combined via bilinear filtering.
    vec3 halo = 0.116 * tap(texCoord);
    halo += 0.204 * (tap(texCoord + stepUV * 1.47) + tap(texCoord - stepUV * 1.47));
    halo += 0.139 * (tap(texCoord + stepUV * 3.43) + tap(texCoord - stepUV * 3.43));
    halo += 0.071 * (tap(texCoord + stepUV * 5.39) + tap(texCoord - stepUV * 5.39));
    halo += 0.028 * (tap(texCoord + stepUV * 7.35) + tap(texCoord - stepUV * 7.35));
    fragColor = vec4(halo, 1.0);
}
