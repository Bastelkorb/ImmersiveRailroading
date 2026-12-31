#version 120
varying vec4 color;
varying vec2 uv;
varying vec2 light;
varying vec3 normal;
varying vec3 view;
void main() {
    gl_Position = ftransform();
    color = gl_Color;
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    light = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    normal = normalize(gl_NormalMatrix * gl_Normal);
    view = (gl_ModelViewMatrix * gl_Vertex).xyz;
}
