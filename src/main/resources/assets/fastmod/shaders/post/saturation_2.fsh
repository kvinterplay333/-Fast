#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D InSampler;
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;


const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

void main() {
    vec4 pixel = texture(InSampler, texCoord);
    vec3 neutral = vec3(dot(pixel.rgb, LUMA));
    float chroma = max(max(pixel.r,pixel.g),pixel.b)-min(min(pixel.r,pixel.g),pixel.b);
    float gain = 1.0 + 0.38 * (1.0 - smoothstep(0.1, 0.9, chroma));
    vec3 rgb = neutral + gain * (pixel.rgb - neutral);
    
    fragColor = vec4(clamp(rgb, 0.0, 1.0), pixel.a);
}
