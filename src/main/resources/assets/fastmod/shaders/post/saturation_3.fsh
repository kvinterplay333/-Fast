#version 150
uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;
void main() {
    vec4 c = texture(InSampler, texCoord);
    float l = dot(c.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 d = c.rgb - vec3(l);
    float hi = max(max(d.r,d.g),d.b);
    float lo = min(min(d.r,d.g),d.b);
    float limit = min((1.0-l)/max(hi,0.00001),l/max(-lo,0.00001));
    float gain = min(10.0, max(1.0,limit));
    fragColor = vec4(clamp(vec3(l)+d*gain,0.0,1.0),c.a);
}
