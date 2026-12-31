#version 120
uniform sampler2D texture;
varying vec2 uv;
void main() {
    vec4 result = texture2D(texture, uv);
    if (result.a < 0.1) discard;
    gl_FragData[0] = result;
}
