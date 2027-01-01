#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:light.glsl>
#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in vec3 Normal;
// These are the same for a whole model, see ModelFormats
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 NormalX;
layout(location = 6) in vec3 NormalY;
layout(location = 7) in vec3 NormalZ;
layout(location = 8) in float LightKind;

uniform sampler2D Sampler2;

layout(location = 0) out float sphericalVertexDistance;
layout(location = 1) out float cylindricalVertexDistance;
layout(location = 2) out vec4 vertexColor;
layout(location = 3) out vec4 lightMapColor;
layout(location = 4) out vec2 texCoord0;

// Screens have a light of only one pixel since 26.1
vec4 lightAt(ivec2 levels) {
    return texelFetch(Sampler2, min(levels, textureSize(Sampler2, 0) - 1), 0);
}

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    sphericalVertexDistance = fog_spherical_distance(view.xyz);
    cylindricalVertexDistance = fog_cylindrical_distance(view.xyz);

    if (LightKind > 1.5) {
        // Flat, as on a screen
        vertexColor = Color;
        lightMapColor = vec4(1.0);
    } else if (LightKind > 0.5) {
        // Lights up by itself
        vertexColor = Color;
        lightMapColor = lightAt(ivec2(15, 15));
    } else {
        vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, normalize(mat3(NormalX, NormalY, NormalZ) * Normal), Color);
        lightMapColor = lightAt(UV2 / 16);
    }
    texCoord0 = UV0;
}
