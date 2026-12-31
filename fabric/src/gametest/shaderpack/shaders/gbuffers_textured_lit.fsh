#version 120
// Slightly brown, so that it can be told from the game. Shows wrong light, normals, textures and shadows.
uniform sampler2D texture;
uniform sampler2D lightmap;
uniform sampler2D shadowtex0;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
varying vec4 color;
varying vec2 uv;
varying vec2 light;
varying vec3 normal;
varying vec3 view;
void main() {
    vec4 result = texture2D(texture, uv) * color;
    if (result.a < 0.1) discard;
    vec3 up = mat3(gbufferModelViewInverse) * normalize(normal);
    result.rgb *= texture2D(lightmap, light).rgb * (0.75 + 0.25 * up.y) * vec3(1.1, 1.0, 0.85);
    vec4 sun = shadowProjection * (shadowModelView * (gbufferModelViewInverse * vec4(view, 1.0)));
    vec3 place = sun.xyz / sun.w * 0.5 + 0.5;
    if (all(greaterThan(place, vec3(0.0))) && all(lessThan(place, vec3(1.0))) && texture2D(shadowtex0, place.xy).r < place.z - 0.001) {
        result.rgb *= 0.5;
    }
    gl_FragData[0] = result;
}
