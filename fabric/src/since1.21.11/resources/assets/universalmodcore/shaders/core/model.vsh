#version 330

#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in vec3 Normal;

uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec2 texCoord0;

// Screens have a light of only one pixel since 26.1
vec4 lightAt(ivec2 levels) {
    return texelFetch(Sampler2, min(levels, textureSize(Sampler2, 0) - 1), 0);
}

// Models do not move their textures. See RenderContext for what the matrix holds instead:
// how to turn the normals, and in the last column the light of the block, of the sky and the kind of light
void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    sphericalVertexDistance = fog_spherical_distance(view.xyz);
    cylindricalVertexDistance = fog_cylindrical_distance(view.xyz);

    vec4 light = TextureMat[3];
    if (light.z > 1.5) {
        // Flat, as on a screen
        vertexColor = Color;
        lightMapColor = vec4(1.0);
    } else if (light.z > 0.5) {
        // Lights up by itself
        vertexColor = Color;
        lightMapColor = lightAt(ivec2(15, 15));
    } else {
        vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, normalize(mat3(TextureMat) * Normal), Color);
        lightMapColor = lightAt(ivec2(light.xy));
    }
    texCoord0 = UV0;
}
