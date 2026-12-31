#version 120
uniform sampler2D texture;
varying vec4 color;
varying vec2 uv;
void main() {
    vec4 result = texture2D(texture, uv) * color;
    if (result.a < 0.01) discard;
    gl_FragData[0] = result;
}
