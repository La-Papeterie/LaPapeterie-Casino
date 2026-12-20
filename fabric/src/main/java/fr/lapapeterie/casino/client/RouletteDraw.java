package fr.lapapeterie.casino.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.lapapeterie.casino.CasinoMod;
import fr.lapapeterie.casino.table.RouletteLayout;
import fr.lapapeterie.casino.table.RouletteTableEntity;
import fr.lapapeterie.casino.table.TableKind;
import fr.minevegas.casino.RouletteRenderGeometry;
import fr.lapapeterie.casino.table.RouletteWheel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;


/** Rendu de la grande table de roulette : tapis de mise, jetons posés et roue MineVegas qui tourne en direct. */
final class RouletteDraw {
    private RouletteDraw() {}

    static final ResourceLocation BOARD = new ResourceLocation(CasinoMod.MODID, "textures/gui/roulette_board.png");
    private static final ResourceLocation BOARD_TABLE = new ResourceLocation(CasinoMod.MODID, "textures/gui/roulette_board_table.png");
    private static final ResourceLocation WHEEL = new ResourceLocation("roulettecasino", "textures/entity/roulette_wheel.png");
    private static final ResourceLocation GOLD = new ResourceLocation("minecraft", "textures/block/gold_block.png");
    private static final float S = TableKind.SCALE;
    /** Centre de la roue sur la table (pixels) et agrandissement de la roue MineVegas. */
    static final float WX = 10, WZ = 16, WS = 1.45f;

    static void table(BigTableRenderer r, RouletteTableEntity t, PoseStack ps, MultiBufferSource buf, int light, float pt) {
        board(ps, buf, light);
        RouletteCamera.seen(t.getBlockPos());
        // jetons, regroupés par case
        java.util.Map<Long, int[]> spots = new java.util.LinkedHashMap<>();
        java.util.Map<Long, float[]> pos = new java.util.HashMap<>();
        for (RouletteTableEntity.Bet b : t.bets) {
            int[] c = spots.computeIfAbsent(b.mask, k -> new int[8]);
            for (int i = 0; i < 8; i++) c[i] += b.chips[i];
            pos.put(b.mask, new float[]{b.x, b.y});
        }
        spots.forEach((mask, c) -> {
            float[] p = pos.get(mask);
            float x = RouletteLayout.TX0 + p[0] * RouletteLayout.K, z = RouletteLayout.TZ0 - p[1] * RouletteLayout.K;
            float y = 13.06f;
            for (int i = 7; i >= 0; i--) {
                if (c[i] <= 0) continue;
                int n = Math.min(c[i], 10);
                r.chipStack(ps, buf, i, n, x, y, z, 0.95f, light);
                y += n * 0.4f;
            }
        });
        // roue
        long gt = t.getLevel() == null ? 0 : t.getLevel().getGameTime();
        double el = t.phase == RouletteTableEntity.SPINNING ? gt + pt - t.spinStart : RouletteWheel.SPIN + 40;
        ps.pushPose();
        ps.translate(WX, 13, -WZ);
        ps.scale(1 / S, 1, 1 / S);
        ps.scale(16 * WS, 16 * WS, 16 * WS);
        ps.translate(0, -11.5f / 16, 0);
        wheel(ps, buf, light, t.rest, t.number, el);
        ps.popPose();
    }

    private static void board(PoseStack ps, MultiBufferSource buf, int light) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucent(BOARD_TABLE));
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        float x0 = RouletteLayout.TX0, x1 = x0 + RouletteLayout.W * RouletteLayout.K;
        float zb = RouletteLayout.TZ0, zf = zb - RouletteLayout.H * RouletteLayout.K, y = 13.03f;
        float[][] v = {{x0, zb, 0, 0}, {x0, zf, 0, 1}, {x1, zf, 1, 1}, {x1, zb, 1, 0}};
        for (float[] p : v)
            vc.vertex(m, p[0], y, -p[1]).color(255, 255, 255, 255).uv(p[2], p[3]).overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light).normal(n, 0, 1, 0).endVertex();
    }

    // -------------------------------------------------------------------- roue

    private static final float DR = 9.4f, DY = 13.4f;
    private static final float POCKET_IN = 5.6f, POCKET_OUT = 7.6f;
    private static final int RED = 0xFFB81C24, BLACK = 0xFF17171B, GREEN = 0xFF0E8A3A;

    /** Repère : 1 unité = 1 bloc, origine au centre de la roue (comme le rendu MineVegas). */
    static void wheel(PoseStack ps, MultiBufferSource buf, int light, float rest, int number, double t) {
        bowl(ps, buf, light);
        double w = number < 0 ? rest : RouletteWheel.wheel(rest, number, t);
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotationY((float) w));
        pockets(ps, buf, light);
        numbers(ps, buf, light);
        VertexConsumer gold = buf.getBuffer(RenderType.entityCutout(GOLD));
        box(ps, gold, light, -0.8f, DY, -0.8f, 0.8f, DY + 2.6f, 0.8f);
        box(ps, gold, light, -0.3f, DY + 2.6f, -0.3f, 0.3f, DY + 3.4f, 0.3f);
        box(ps, gold, light, -2.6f, DY + 1.8f, -0.25f, 2.6f, DY + 2.3f, 0.25f);
        box(ps, gold, light, -0.25f, DY + 1.8f, -2.6f, 0.25f, DY + 2.3f, 2.6f);
        for (int i = 0; i < 4; i++) { // pommeaux au bout des branches
            float x = i == 0 ? 2.6f : i == 1 ? -2.6f : 0, z = i == 2 ? 2.6f : i == 3 ? -2.6f : 0;
            box(ps, gold, light, x - 0.45f, DY + 1.6f, z - 0.45f, x + 0.45f, DY + 2.5f, z + 0.45f);
        }
        ps.popPose();
        if (number < 0) return;
        double[] b = RouletteWheel.ball(rest, number, t);
        double rad = 6.7 + (9.0 - 6.7) * b[1], h = DY + 0.5 + 0.5 * b[1] + 1.2 * b[2];
        ps.pushPose();
        ps.translate(rad * Math.sin(b[0]) / 16, h / 16, -rad * Math.cos(b[0]) / 16);
        ps.mulPose(new Quaternionf().rotationXYZ((float) (b[0] * 3), 0, (float) (b[0] * 2)));
        mesh(ps, buf.getBuffer(RenderType.entityCutout(WHEEL)), RouletteRenderGeometry.ball(), light);
        ps.popPose();
    }

    private static final ResourceLocation WOOD = new ResourceLocation("roulettecasino", "textures/block/furniture_wood.png");

    /** Cuvette fixe : flanc, moulure, rebord bombé, jonc doré, piste inclinée et déflecteurs. */
    private static void bowl(PoseStack ps, MultiBufferSource buf, int light) {
        VertexConsumer wood = buf.getBuffer(RenderType.entityCutoutNoCull(WOOD));
        turned(ps, wood, light, 0xFFFFFFFF, 11.9f, 11.5f, 11.9f, 12.3f, 11.6f, 12.7f, 11.6f, DY + 0.7f,
                11.9f, DY + 1.1f, 11.7f, DY + 1.6f, 11.1f, DY + 1.85f, 10.5f, DY + 1.6f);
        turned(ps, wood, light, 0xFF9A7A66, 10.3f, DY + 1.3f, DR + 0.05f, DY - 0.05f);
        VertexConsumer gold = buf.getBuffer(RenderType.entityCutoutNoCull(GOLD));
        turned(ps, gold, light, 0xFFFFFFFF, 10.5f, DY + 1.6f, 10.3f, DY + 1.3f);
        turned(ps, gold, light, 0xFFFFFFFF, 11.95f, 12.3f, 11.65f, 12.7f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4, d = 0.07;
            // losange posé sur la piste inclinée
            face(ps, gold, light, 0xFFFFFFFF, 0, 1, 0,
                    polar(10.3, a, DY + 1.45f), polar(9.95, a + d, DY + 1.05f), polar(9.6, a, DY + 0.45f), polar(9.95, a - d, DY + 1.05f));
        }
    }

    /** Plateau tournant : 37 cases dans l'ordre réel, séparateurs dorés et cône central. */
    private static void pockets(PoseStack ps, MultiBufferSource buf, int light) {
        VertexConsumer paint = buf.getBuffer(RenderType.entityCutoutNoCull(TableGeometry.WHITE.loc()));
        for (int i = 0; i < 37; i++) {
            double a0 = (i - 0.5) * RouletteWheel.STEP, a1 = (i + 0.5) * RouletteWheel.STEP;
            int n = RouletteWheel.ORDER[i];
            int c = n == 0 ? GREEN : RouletteLayout.red(n) ? RED : BLACK;
            int deep = 0xFF000000 | ((c >> 16 & 255) * 2 / 3) << 16 | ((c >> 8 & 255) * 2 / 3) << 8 | (c & 255) * 2 / 3;
            sector(ps, paint, light, deep, POCKET_OUT, DY, POCKET_IN, DY, a0, a1);
            sector(ps, paint, light, c, DR, DY, POCKET_OUT, DY, a0, a1);
        }
        VertexConsumer gold = buf.getBuffer(RenderType.entityCutoutNoCull(GOLD));
        for (int i = 0; i < 37; i++) {
            double a = (i + 0.5) * RouletteWheel.STEP;
            face(ps, gold, light, 0xFFFFFFFF, (float) Math.cos(a), 0, (float) Math.sin(a),
                    polar(POCKET_IN, a, DY), polar(POCKET_OUT, a, DY), polar(POCKET_OUT, a, DY + 0.3f), polar(POCKET_IN, a, DY + 0.3f));
            sector(ps, gold, light, 0xFFFFFFFF, DR, DY + 0.03f, POCKET_OUT, DY + 0.03f, a - 0.008, a + 0.008);
        }
        turned(ps, gold, light, 0xFFFFFFFF, POCKET_OUT + 0.1f, DY + 0.05f, POCKET_OUT - 0.1f, DY + 0.05f);
        turned(ps, gold, light, 0xFFFFFFFF, DR + 0.05f, DY + 0.05f, DR - 0.15f, DY + 0.05f);
        turned(ps, gold, light, 0xFFFFFFFF, POCKET_IN, DY, POCKET_IN - 0.2f, DY + 0.55f, 4.8f, DY + 0.65f);
        VertexConsumer wood = buf.getBuffer(RenderType.entityCutoutNoCull(WOOD));
        turned(ps, wood, light, 0xFFFFFFFF, 4.8f, DY + 0.65f, 2, DY + 1.35f);
        gold = buf.getBuffer(RenderType.entityCutoutNoCull(GOLD)); // le tampon est partagé : à redemander après le bois
        turned(ps, gold, light, 0xFFFFFFFF, 2, DY + 1.35f, 1.4f, DY + 1.7f, 0, DY + 1.8f);
    }

    private static void numbers(PoseStack ps, MultiBufferSource buf, int light) {
        Font font = Minecraft.getInstance().font;
        float s = 0.105f / 16;
        for (int i = 0; i < 37; i++) {
            double a = i * RouletteWheel.STEP;
            String txt = Integer.toString(RouletteWheel.ORDER[i]);
            float[] p = polar((DR + POCKET_OUT) / 2, a, DY + 0.08f);
            ps.pushPose();
            ps.translate(p[0], p[1], p[2]);
            ps.mulPose(new Quaternionf().rotationY((float) -a).rotateX((float) (Math.PI / 2)));
            ps.scale(s, s, s);
            font.drawInBatch(txt, -(font.width(txt) - 1) / 2f, -3.5f, 0xFFFFFFFF, false, ps.last().pose(), buf,
                    Font.DisplayMode.POLYGON_OFFSET, 0, light);
            ps.popPose();
        }
    }

    /** Point à r pixels du centre, à l'angle a (0 = -z, comme la bille), en blocs. */
    private static float[] polar(double r, double a, float y) {
        return new float[]{(float) (r * Math.sin(a) / 16), y / 16, (float) (-r * Math.cos(a) / 16)};
    }

    /** Surface de révolution ; profil {rayon, y, rayon, y…} parcouru de l'extérieur vers le centre. */
    private static void turned(PoseStack ps, VertexConsumer vc, int light, int color, float... p) {
        int seg = 48;
        for (int k = 0; k + 3 < p.length; k += 2)
            for (int i = 0; i < seg; i++)
                sector(ps, vc, light, color, p[k], p[k + 1], p[k + 2], p[k + 3], 2 * Math.PI * i / seg, 2 * Math.PI * (i + 1) / seg);
    }

    private static void sector(PoseStack ps, VertexConsumer vc, int light, int color, float r0, float y0, float r1, float y1,
                               double a0, double a1) {
        float len = (float) Math.hypot(y1 - y0, r0 - r1);
        float nr = len == 0 ? 0 : (y1 - y0) / len, ny = len == 0 ? 1 : (r0 - r1) / len;
        double am = (a0 + a1) / 2;
        face(ps, vc, light, color, nr * (float) Math.sin(am), ny, -nr * (float) Math.cos(am),
                polar(r0, a0, y0), polar(r0, a1, y0), polar(r1, a1, y1), polar(r1, a0, y1));
    }

    private static void face(PoseStack ps, VertexConsumer vc, int light, int color, float nx, float ny, float nz, float[]... p) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        for (int i = 0; i < 4; i++)
            vc.vertex(m, p[i][0], p[i][1], p[i][2]).color(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                    .uv(i == 1 || i == 2 ? 0.25f : 0, i > 1 ? 0.25f : 0).overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light).normal(n, nx, ny, nz).endVertex();
    }

    private static void box(PoseStack ps, VertexConsumer vc, int light, float x0, float y0, float z0, float x1, float y1, float z1) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        x0 /= 16; y0 /= 16; z0 /= 16; x1 /= 16; y1 /= 16; z1 /= 16;
        float[][] f = {
                {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0},
                {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0},
                {x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 0, 0, -1},
                {x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1},
                {x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0},
                {x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0}};
        float[][] uv = {{0, 1}, {0, 0}, {1, 0}, {1, 1}};
        for (float[] q : f)
            for (int i = 0; i < 4; i++)
                vc.vertex(m, q[i * 3], q[i * 3 + 1], q[i * 3 + 2]).color(255, 255, 255, 255).uv(uv[i][0] * 0.25f, uv[i][1] * 0.25f)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, q[12], q[13], q[14]).endVertex();
    }

    private static void mesh(PoseStack ps, VertexConsumer vc, float[] d, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        for (int q = 0; q + 23 <= d.length; q += 23) {
            for (int i = 0; i < 4; i++) {
                int o = q + i * 5;
                vc.vertex(m, d[o] / 16, d[o + 1] / 16, d[o + 2] / 16).color(255, 255, 255, 255).uv(d[o + 3], d[o + 4])
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, d[q + 20], d[q + 21], d[q + 22]).endVertex();
            }
        }
    }
}
