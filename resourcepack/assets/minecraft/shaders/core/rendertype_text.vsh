#version 330

// BookText animated text shader (Minecraft 1.21.11).
// Text whose color has the BookText marker (R&3==1, G&3==2) gets the effect id stored in B&7.
// 1 shake  2 wave  3 rainbow  4 pulse  5 glitch  6 bounce  7 flicker

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:globals.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;

float bt_hash(float n) { return fract(sin(n) * 43758.5453123); }

vec3 bt_hsv(float h, float s, float v) {
    vec3 k = clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
    return v * mix(vec3(1.0), k, s);
}

void main() {
    vec3 pos = Position;
    vec4 col = Color;

    ivec3 c8 = ivec3(round(Color.rgb * 255.0));
    int effect = 0;
    if ((c8.r & 3) == 1 && (c8.g & 3) == 2) effect = c8.b & 7;

    vec2 off = vec2(0.0);
    if (effect != 0) {
        float t = GameTime * 1200.0;            // seconds
        float glyph = float(gl_VertexID / 4);   // every letter is one quad of 4 vertices

        if (effect == 1) {                      // SHAKE
            float st = floor(t * 24.0);
            off = vec2(bt_hash(glyph * 1.731 + st) - 0.5, bt_hash(glyph * 3.117 + st + 17.0) - 0.5) * 1.8;
        } else if (effect == 2) {               // WAVE
            off.y = sin(t * 6.0 + glyph * 0.55) * 1.6;
        } else if (effect == 3) {               // RAINBOW
            col.rgb = bt_hsv(fract(t * 0.35 + glyph * 0.06), 0.9, 0.85);
        } else if (effect == 4) {               // PULSE
            col.a *= 0.3 + 0.7 * (0.5 + 0.5 * sin(t * 3.5));
        } else if (effect == 5) {               // GLITCH
            float st = floor(t * 14.0);
            float block = floor(glyph / 3.0);
            off = vec2(bt_hash(glyph + st) - 0.5, bt_hash(glyph * 2.0 + st) - 0.5) * 0.5;
            if (bt_hash(block * 7.13 + st * 1.37) > 0.82) {
                off.x += (bt_hash(block + st * 3.1) - 0.5) * 7.0;
                col.rgb = bt_hash(st + block) > 0.5 ? vec3(0.9, 0.05, 0.1) : vec3(0.0, 0.75, 0.85);
            }
        } else if (effect == 6) {               // BOUNCE
            off.y = -abs(sin(t * 5.0 - glyph * 0.45)) * 2.5;
        } else if (effect == 7) {               // FLICKER
            float st = floor(t * 9.0);
            if (bt_hash(glyph * 5.37 + st) < 0.22 || bt_hash(st * 0.77) < 0.08) col.a *= 0.15;
        }
    }

    bool gui = ProjMat[3][3] != 0.0;            // orthographic projection = GUI (books, chat, menus)
    if (gui) pos.xy += off;

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    if (!gui && effect != 0) {                  // world text (signs etc.): offset in screen pixels
        gl_Position.xy += vec2(off.x, -off.y) * (4.0 / ScreenSize) * gl_Position.w;
    }

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexColor = col * texelFetch(Sampler2, UV2 / 16, 0);
    texCoord0 = UV0;
}
