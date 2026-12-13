#version 150
uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

const float GAIN = 10.0;
const vec3 LUMA = vec3(0.299, 0.587, 0.114);

void main() {
    vec4 pixel = texture(InSampler, texCoord);
    vec3 neutral = vec3(dot(pixel.rgb, LUMA));
    vec3 rgb = neutral + GAIN * (pixel.rgb - neutral);
    fragColor = vec4(clamp(rgb, 0.0, 1.0), pixel.a);
}
