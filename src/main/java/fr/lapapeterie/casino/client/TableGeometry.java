package fr.lapapeterie.casino.client;

import fr.lapapeterie.casino.table.TableKind;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Géométrie des grandes tables, construite une fois à partir d'un masque au pixel près.
 * Repère local en pixels : x vers la droite (0..largeur×16), z de l'avant (joueurs) vers le fond, y vers le haut.
 */
public final class TableGeometry {
    public record Tex(ResourceLocation loc, float u0, float v0, float u1, float v1, int tile) {
        static Tex of(String path, int tile) { return new Tex(new ResourceLocation("roulettecasino", "textures/" + path + ".png"), 0, 0, 1, 1, tile); }
    }

    /** Un quadrilatère : 4 sommets (x, y, z, u, v), normale, couleur ARGB, pleine lumière ou non. */
    public record Quad(Tex tex, float[] v, float nx, float ny, float nz, int color, boolean glow) {}

    static final Tex FELT = new Tex(new ResourceLocation("roulettecasino", "textures/gui/floating_felt.png"), 0, 0, 0.5f, 0.5f, 32);
    static final Tex WOOD = Tex.of("block/furniture_wood", 32);
    static final Tex WOOD_SIDE = Tex.of("block/bj_side", 16);
    static final Tex BLACK = Tex.of("block/furniture_black", 32);
    static final Tex LEATHER = Tex.of("block/bj_leather", 16);
    static final Tex BRASS = Tex.of("block/furniture_brass", 32);
    static final Tex GOLD = Tex.of("block/gold", 16);
    static final Tex WHITE = Tex.of("block/ivory", 16);

    private static final Map<TableKind, List<Quad>> CACHE = new EnumMap<>(TableKind.class);

    public static List<Quad> of(TableKind kind) {
        return CACHE.computeIfAbsent(kind, k -> k == TableKind.BLACKJACK ? blackjack() : k == TableKind.ROULETTE ? roulette() : poker());
    }

    // ------------------------------------------------------------------ masques

    private static boolean[][] blackjackMask() {
        int w = 48, d = 32;
        boolean[][] m = new boolean[w][d];
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            double dx = (x + 0.5 - 24) / 24.0, dz = (d - (z + 0.5)) / 31.0;
            m[x][z] = dx * dx + dz * dz <= 1.0;
        }
        return m;
    }

    private static boolean[][] pokerMask() {
        int w = 64, d = 32;
        boolean[][] m = new boolean[w][d];
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            double cx = Math.max(16, Math.min(48, x + 0.5));
            double dx = x + 0.5 - cx, dz = z + 0.5 - 16;
            m[x][z] = dx * dx + dz * dz <= 15.8 * 15.8;
        }
        return m;
    }

    /** Distance (en pixels, 4-voisinage) jusqu'au bord du masque. */
    private static int[][] dist(boolean[][] m) {
        int w = m.length, d = m[0].length;
        int[][] r = new int[w][d];
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) r[x][z] = m[x][z] ? Integer.MAX_VALUE : -1;
        boolean changed = true;
        for (int level = 0; changed; level++) {
            changed = false;
            for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
                if (r[x][z] != Integer.MAX_VALUE) continue;
                if (edgeAt(r, x, z, level)) { r[x][z] = level; changed = true; }
            }
            if (!changed) {
                for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) if (r[x][z] == Integer.MAX_VALUE) { changed = true; break; }
            }
        }
        return r;
    }

    private static boolean edgeAt(int[][] r, int x, int z, int level) {
        int[][] n = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] o : n) {
            int a = x + o[0], b = z + o[1];
            int v = a < 0 || b < 0 || a >= r.length || b >= r[0].length ? -1 : r[a][b];
            if (v == level - 1 || (level == 0 && v == -1)) return true;
        }
        return false;
    }

    private interface Sel { boolean in(int x, int z); }

    // ------------------------------------------------------------- briques

    private static final class B {
        final List<Quad> q = new ArrayList<>();
        final int w, d;
        B(int w, int d) { this.w = w; this.d = d; }

        /** Dessus d'une zone, découpé en bandes (une par rangée et par tuile de texture). */
        void top(Sel s, float y, Tex t, int color, boolean glow) {
            for (int z = 0; z < d; z++) {
                int x = 0;
                while (x < w) {
                    if (!s.in(x, z)) { x++; continue; }
                    int x0 = x;
                    while (x < w && s.in(x, z) && (x == x0 || x % t.tile() != 0)) x++;
                    quadH(x0, x, z, z + 1, y, t, color, glow, true);
                }
            }
        }

        void bottom(Sel s, float y, Tex t, int color) {
            for (int z = 0; z < d; z++) {
                int x = 0;
                while (x < w) {
                    if (!s.in(x, z)) { x++; continue; }
                    int x0 = x;
                    while (x < w && s.in(x, z) && (x == x0 || x % t.tile() != 0)) x++;
                    quadH(x0, x, z, z + 1, y, t, color, false, false);
                }
            }
        }

        /** Faces verticales au bord d'une zone, de y0 à y1. */
        void sides(Sel s, float y0, float y1, Tex t, int color, boolean glow, float out) {
            for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
                if (!s.in(x, z)) continue;
                if (x == 0 || !s.in(x - 1, z)) side(x - out, z, x - out, z + 1, y0, y1, -1, 0, t, color, glow, z);
                if (x == w - 1 || !s.in(x + 1, z)) side(x + 1 + out, z + 1, x + 1 + out, z, y0, y1, 1, 0, t, color, glow, z);
                if (z == 0 || !s.in(x, z - 1)) side(x + 1, z - out, x, z - out, y0, y1, 0, -1, t, color, glow, x);
                if (z == d - 1 || !s.in(x, z + 1)) side(x, z + 1 + out, x + 1, z + 1 + out, y0, y1, 0, 1, t, color, glow, x);
            }
        }

        void quadH(float x0, float x1, float z0, float z1, float y, Tex t, int color, boolean glow, boolean up) {
            float ts = t.tile();
            float uA = lerp(t.u0(), t.u1(), mod(x0, ts) / ts), uB = lerp(t.u0(), t.u1(), (mod(x0, ts) + (x1 - x0)) / ts);
            float vA = lerp(t.v0(), t.v1(), mod(z0, ts) / ts), vB = lerp(t.v0(), t.v1(), (mod(z0, ts) + (z1 - z0)) / ts);
            if (up) {
                q.add(new Quad(t, new float[]{x0, y, z0, uA, vA, x0, y, z1, uA, vB, x1, y, z1, uB, vB, x1, y, z0, uB, vA}, 0, 1, 0, color, glow));
            } else {
                q.add(new Quad(t, new float[]{x0, y, z0, uA, vA, x1, y, z0, uB, vA, x1, y, z1, uB, vB, x0, y, z1, uA, vB}, 0, -1, 0, color, glow));
            }
        }

        void side(float xa, float za, float xb, float zb, float y0, float y1, float nx, float nz, Tex t, int color, boolean glow, int along) {
            float ts = t.tile();
            float u0 = lerp(t.u0(), t.u1(), mod(along, ts) / ts), u1 = lerp(t.u0(), t.u1(), (mod(along, ts) + 1) / ts);
            float v0 = lerp(t.v0(), t.v1(), (16 - y1) / 16f), v1 = lerp(t.v0(), t.v1(), (16 - y0) / 16f);
            q.add(new Quad(t, new float[]{xa, y1, za, u0, v0, xa, y0, za, u0, v1, xb, y0, zb, u1, v1, xb, y1, zb, u1, v0}, nx, 0, nz, color, glow));
        }

        /** Rail rembourré en gradins : h[k] = hauteur à k pixels du bord. */
        void rail(boolean[][] m, int[][] dd, float[] h, Tex t, int color) {
            for (int k = 0; k < h.length; k++) {
                int n = k;
                top((x, z) -> m[x][z] && dd[x][z] == n, h[k], t, color, false);
                if (k > 0) sides((x, z) -> m[x][z] && dd[x][z] >= n, Math.min(h[k - 1], h[k]), Math.max(h[k - 1], h[k]), t, color, false, 0);
            }
        }

        /** Pièce tournée autour d'un axe vertical ; profil {y, rayon, y, rayon…} du bas vers le haut. */
        void lathe(float cx, float cz, Tex t, int color, float... p) {
            int seg = 16;
            for (int k = 0; k + 3 < p.length; k += 2) {
                float y0 = p[k], r0 = p[k + 1], y1 = p[k + 2], r1 = p[k + 3];
                float len = (float) Math.hypot(y1 - y0, r0 - r1);
                if (len == 0) continue;
                float nr = (y1 - y0) / len, ny = (r0 - r1) / len;
                for (int i = 0; i < seg; i++) {
                    double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
                    float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                    float u0 = i / (float) seg, u1 = (i + 1) / (float) seg;
                    q.add(new Quad(t, new float[]{cx + r1 * c0, y1, cz + r1 * s0, u0, 0, cx + r0 * c0, y0, cz + r0 * s0, u0, 1,
                            cx + r0 * c1, y0, cz + r0 * s1, u1, 1, cx + r1 * c1, y1, cz + r1 * s1, u1, 0},
                            nr * (float) Math.cos((a0 + a1) / 2), ny, nr * (float) Math.sin((a0 + a1) / 2), color, false));
                }
            }
        }

        /** Pavé aux cotes libres (non arrondies au pixel). */
        void cube(float x0, float y0, float z0, float x1, float y1, float z1, Tex t, int color) {
            float[][] f = {
                    {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0},
                    {x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0},
                    {x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0, 0, -1},
                    {x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0, 0, 1},
                    {x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0},
                    {x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0}};
            for (float[] s : f)
                q.add(new Quad(t, new float[]{s[0], s[1], s[2], 0, 0.75f, s[3], s[4], s[5], 0.75f, 0.75f, s[6], s[7], s[8], 0.75f, 0, s[9], s[10], s[11], 0, 0},
                        s[12], s[13], s[14], color, false));
        }

        /** Pavé plein (pieds, socles). */
        void box(float x0, float y0, float z0, float x1, float y1, float z1, Tex t, int color) {
            int ix0 = Math.round(x0), ix1 = Math.round(x1), iz0 = Math.round(z0), iz1 = Math.round(z1);
            Sel s = (x, z) -> x >= ix0 && x < ix1 && z >= iz0 && z < iz1;
            top(s, y1, t, color, false);
            bottom(s, y0, t, color);
            sides(s, y0, y1, t, color, false, 0);
        }
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static float mod(float a, float m) { return ((a % m) + m) % m; }

    // -------------------------------------------------------------- chaise

    private static List<Quad> chair;

    /** Chaise de casino autour de (0, 0), dossier vers les z négatifs (côté opposé à la table). */
    static List<Quad> chair() {
        if (chair != null) return chair;
        B b = new B(0, 0);
        Tex wood = vanilla("dark_oak_planks"), cloth = vanilla("red_wool"), gold = vanilla("gold_block");
        int white = 0xFFFFFFFF;
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                float x = sx * 4.1f, z = sz * 4.1f;
                b.lathe(x, z, gold, white, 0, 0.75f, 0.8f, 0.6f);
                b.lathe(x, z, wood, white, 0.8f, 0.55f, 2, 0.8f, 4.8f, 0.6f, 6, 1);
            }
        for (int s = -1; s <= 1; s += 2) {
            b.cube(s * 4.1f - 0.3f, 2, -4.1f, s * 4.1f + 0.3f, 2.5f, 4.1f, wood, white);
        }
        b.cube(-4.1f, 2, -0.3f, 4.1f, 2.5f, 0.3f, wood, white);
        // assise ronde : ceinture en bois, jonc doré et coussin bombé
        b.lathe(0, 0, wood, white, 5.9f, 0, 5.9f, 5.8f, 6.9f, 6);
        b.lathe(0, 0, gold, white, 6.9f, 6, 7.15f, 5.8f);
        b.lathe(0, 0, cloth, white, 7.15f, 5.8f, 7.7f, 5.5f, 8.1f, 4.4f, 8.25f, 0);
        // dossier : montants, panneau capitonné, traverse et pommeaux
        for (int s = -1; s <= 1; s += 2) {
            b.cube(s * 4.3f - 0.55f, 6.5f, -5.4f, s * 4.3f + 0.55f, 16.4f, -4.3f, wood, white);
            b.lathe(s * 4.3f, -4.85f, gold, white, 16.4f, 0.4f, 16.9f, 0.85f, 17.5f, 0.7f, 17.9f, 0);
        }
        b.cube(-3.75f, 9.6f, -5.2f, 3.75f, 15.4f, -4.4f, cloth, white);
        b.cube(-3, 10.4f, -4.4f, 3, 14.6f, -3.95f, cloth, white);
        b.cube(-3.75f, 15.4f, -5.3f, 3.75f, 16.5f, -4.4f, wood, white);
        b.cube(-3.75f, 15.75f, -4.4f, 3.75f, 16.05f, -4.25f, gold, white);
        b.cube(-3.75f, 8.8f, -5.2f, 3.75f, 9.6f, -4.5f, wood, white);
        return chair = b.q;
    }

    private static Tex vanilla(String name) {
        return new Tex(new ResourceLocation("minecraft", "textures/block/" + name + ".png"), 0, 0, 1, 1, 16);
    }

    // -------------------------------------------------------------- tables

    private static List<Quad> blackjack() {
        boolean[][] m = blackjackMask();
        int[][] dd = dist(m);
        B b = new B(48, 32);
        int white = 0xFFFFFFFF;
        Sel inside = (x, z) -> m[x][z];
        Sel rim = (x, z) -> m[x][z] && dd[x][z] < 3;
        Sel felt = (x, z) -> m[x][z] && dd[x][z] >= 3;
        Sel body = (x, z) -> m[x][z] && dd[x][z] >= 6;
        Sel foot = (x, z) -> m[x][z] && dd[x][z] == 3 && z < 22;
        // plateau
        b.rail(m, dd, new float[]{13.9f, 14.8f, 14.3f}, LEATHER, 0xFF8A4A34);
        b.sides(inside, 11.2f, 11.8f, BRASS, white, false, 0.06f);
        b.top((x, z) -> m[x][z] && dd[x][z] == 3, 13, BRASS, white, false);
        b.sides(inside, 11, 13.9f, WOOD, white, false, 0);
        b.top((x, z) -> felt.in(x, z) && dd[x][z] != 3, 13, FELT, white, false);
        b.sides(felt, 13, 14.3f, WOOD, white, false, 0); // marche intérieure du boudin
        b.bottom(inside, 11, WOOD, 0xFFB0B0B0);
        // pied
        b.sides(body, 0, 11, WOOD_SIDE, white, false, 0);
        b.bottom(body, 0.01f, WOOD_SIDE, white);
        b.sides(body, 0, 1.2f, BRASS, white, false, 0.3f);
        b.sides(body, 9.6f, 10.4f, BRASS, white, false, 0.15f);
        // repose-pieds en laiton, à l'avant
        b.top(foot, 3.5f, BRASS, white, false);
        b.bottom(foot, 2.5f, BRASS, white);
        b.sides(foot, 2.5f, 3.5f, BRASS, white, false, 0);
        for (int x : new int[]{10, 24, 38}) {
            for (int z = 0; z < 32; z++) {
                if (m[x][z] && dd[x][z] == 3 && z < 22) { b.box(x, 0, z, x + 1, 2.5f, z + 1, BRASS, white); break; }
            }
        }
        return b.q;
    }

    private static List<Quad> poker() {
        boolean[][] m = pokerMask();
        int[][] dd = dist(m);
        B b = new B(64, 32);
        int white = 0xFFFFFFFF, dark = 0xFF3A3A40, purple = 0xFFB040FF;
        Sel inside = (x, z) -> m[x][z];
        Sel rim = (x, z) -> m[x][z] && dd[x][z] < 4;
        Sel felt = (x, z) -> m[x][z] && dd[x][z] >= 4;
        Sel led = (x, z) -> m[x][z] && dd[x][z] == 4;
        Sel apron = (x, z) -> m[x][z] && dd[x][z] >= 7;
        // boudin en cuir noir
        b.rail(m, dd, new float[]{14.2f, 15.2f, 15.4f, 14.5f}, LEATHER, dark);
        b.sides(inside, 11, 14.2f, LEATHER, dark, false, 0);
        b.sides(felt, 13, 14.5f, LEATHER, dark, false, 0);
        // tapis noir + bande LED violette
        b.top((x, z) -> felt.in(x, z) && !led.in(x, z), 13, BLACK, white, false);
        b.top(led, 13, BLACK, purple, true);
        b.sides(inside, 12, 12.8f, BLACK, purple, true, 0.02f);
        b.bottom(inside, 11, BLACK, white);
        // tablier et deux pieds-colonnes sur socle métallique
        b.sides(apron, 9, 11, BLACK, white, false, 0);
        b.bottom(apron, 9, BLACK, white);
        for (int cx : new int[]{16, 48}) {
            b.lathe(cx, 16, BRASS, 0xFFD8D8E0, 0, 7, 0.7f, 7, 1.3f, 5.8f, 1.3f, 3.6f);
            b.lathe(cx, 16, BLACK, white, 1.3f, 3.6f, 2.4f, 2.8f, 6.6f, 2.5f, 8, 4, 9, 4.6f);
            b.lathe(cx, 16, BRASS, white, 5.8f, 2.6f, 6.1f, 3.1f, 6.7f, 3.1f, 7, 2.6f);
        }
        return b.q;
    }

    private static boolean[][] rouletteMask() {
        int w = 64, d = 32, r = 7;
        boolean[][] m = new boolean[w][d];
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            double cx = Math.max(r, Math.min(w - r, x + 0.5)), cz = Math.max(r, Math.min(d - r, z + 0.5));
            double dx = x + 0.5 - cx, dz = z + 0.5 - cz;
            m[x][z] = dx * dx + dz * dz <= r * r;
        }
        return m;
    }

    /** Table de roulette : grand rectangle arrondi, boudin de cuir noir, tapis sombre, pieds-colonnes. */
    private static List<Quad> roulette() {
        boolean[][] m = rouletteMask();
        int[][] dd = dist(m);
        B b = new B(64, 32);
        int white = 0xFFFFFFFF, dark = 0xFF2E2E33, felt = 0xFF5A5A62;
        Sel inside = (x, z) -> m[x][z];
        Sel rim = (x, z) -> m[x][z] && dd[x][z] < 4;
        Sel top = (x, z) -> m[x][z] && dd[x][z] >= 4;
        Sel apron = (x, z) -> m[x][z] && dd[x][z] >= 7;
        b.rail(m, dd, new float[]{14.2f, 15.2f, 15.4f, 14.5f}, LEATHER, dark);
        b.sides(inside, 11.2f, 11.8f, BRASS, white, false, 0.06f);
        b.top((x, z) -> m[x][z] && dd[x][z] == 4, 13, BRASS, white, false);
        b.sides(inside, 11, 14.2f, LEATHER, dark, false, 0);
        b.sides(top, 13, 14.5f, LEATHER, dark, false, 0);
        b.top((x, z) -> top.in(x, z) && dd[x][z] != 4, 13, FELT, felt, false);
        b.bottom(inside, 11, BLACK, white);
        b.sides(apron, 9, 11, BLACK, white, false, 0);
        b.bottom(apron, 9, BLACK, white);
        for (int cx : new int[]{14, 50}) {
            b.lathe(cx, 16, BRASS, 0xFFD8D8E0, 0, 7, 0.7f, 7, 1.3f, 5.8f, 1.3f, 3.6f);
            b.lathe(cx, 16, BLACK, white, 1.3f, 3.6f, 2.4f, 2.8f, 6.6f, 2.5f, 8, 4, 9, 4.6f);
            b.lathe(cx, 16, BRASS, white, 5.8f, 2.6f, 6.1f, 3.1f, 6.7f, 3.1f, 7, 2.6f);
        }
        return b.q;
    }
}
