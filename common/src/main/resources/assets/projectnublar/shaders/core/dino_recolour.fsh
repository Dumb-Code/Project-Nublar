#version 330

// The fragment half of the dinosaur layer recolour (F1.5 Task 8c, D587, D920): each texel takes the
// packed hue, and its saturation and lightness move by the packed shifts, each clamped to 0 to 1.
// The texture keeps its own light and dark detail; nothing is multiplied. The tint strength then
// mixes the painted texel with that, and the opacity is the layer's alpha. The maths is
// LayerTint.apply on the CPU; keep the two in step. After it, as vanilla's core/entity:
// the face light, the colour modulator, the hurt overlay, the lightmap and the fog.

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 faceLight;
flat in vec4 recolour;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;

out vec4 fragColor;

// A packed shift byte: 127 is no shift, 0 is -1 and 254 is +1.
float shift_of(float channel) {
    return (round(channel * 255.0) - 127.0) / 127.0;
}

vec3 recoloured(vec3 texel) {
    float high = max(texel.r, max(texel.g, texel.b));
    float low = min(texel.r, min(texel.g, texel.b));
    float lightness = (high + low) * 0.5;
    float saturation = (high - low) / max(1.0e-6, 1.0 - abs(2.0 * lightness - 1.0));
    float hue = round(recolour.r * 255.0) / 256.0;
    float newSaturation = clamp(saturation + shift_of(recolour.g), 0.0, 1.0);
    float newLightness = clamp(lightness + shift_of(recolour.b), 0.0, 1.0);
    float chroma = (1.0 - abs(2.0 * newLightness - 1.0)) * newSaturation;
    vec3 weight = clamp(abs(mod(hue * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
    return clamp(newLightness + chroma * (weight - 0.5), 0.0, 1.0);
}

void main() {
    vec4 color = texture(Sampler0, texCoord0);
#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif
    // The packed alpha byte: the tint strength in the high four bits, the opacity in the low four.
    int strengths = int(round(recolour.a * 255.0));
    float tint = float(strengths >> 4) / 15.0;
    float opacity = float(strengths & 15) / 15.0;
    color.rgb = mix(color.rgb, recoloured(color.rgb), tint);
    color.rgb *= gl_FrontFacing ? faceLight.y : faceLight.x;
    color.a *= opacity;
    color *= ColorModulator;
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
    color *= lightMapColor;

    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
