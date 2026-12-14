#version 150
uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;


const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

void main() {
    vec4 pixel = texture(InSampler, texCoord);
    vec3 neutral = vec3(dot(pixel.rgb, LUMA));
    float chroma = max(max(pixel.r,pixel.g),pixel.b)-min(min(pixel.r,pixel.g),pixel.b);
    float gain = 2.65 - 0.55 * chroma;
    vec3 rgb = neutral + gain * (pixel.rgb - neutral);
    rgb = (rgb - 0.5) * 1.12 + 0.5;
    fragColor = vec4(clamp(rgb, 0.0, 1.0), pixel.a);
}
