#version 330

// The vertex half of the dinosaur layer recolour (F1.5 Task 8c, D587). As vanilla's
// core/entity with PER_FACE_LIGHTING, except that the vertex colour is not lit: it carries the
// packed recolour (LayerRecolour), so the light factor of each face travels on its own.

#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
// The light factor of the face's back (x) and front (y), as vanilla lights the vertex colour.
out vec2 faceLight;
flat out vec4 recolour;
out vec4 lightMapColor;
out vec4 overlayColor;
out vec2 texCoord0;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);

    vec2 light = minecraft_compute_light(Light0_Direction, Light1_Direction, Normal);
    faceLight = vec2(minecraft_mix_light_separate(-light, vec4(1.0)).r,
            minecraft_mix_light_separate(light, vec4(1.0)).r);
    recolour = Color;

    lightMapColor = sample_lightmap(Sampler2, UV2);
    overlayColor = texelFetch(Sampler1, UV1, 0);
    texCoord0 = UV0;
}
