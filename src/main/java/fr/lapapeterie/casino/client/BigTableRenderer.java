package fr.lapapeterie.casino.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.lapapeterie.casino.CasinoMod;
import fr.lapapeterie.casino.table.BigTableBlock;
import fr.lapapeterie.casino.table.BlackjackTableEntity;
import fr.lapapeterie.casino.table.PokerTableEntity;
import fr.lapapeterie.casino.table.TableBlockEntity;
import fr.lapapeterie.casino.table.TableKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Dessine la grande table entière (le bloc lui-même est invisible) avec cartes et jetons. */
public class BigTableRenderer implements BlockEntityRenderer<TableBlockEntity> {
    public static final ResourceLocation CARDS = new ResourceLocation("roulettecasino", "textures/entity/blackjack_cards.png");
    private final Font font;
    private static final float S = TableKind.SCALE;
    /** Taille des cartes et jetons par rapport au dessin agrandi (ils grossissent moins que la table). */
    private static final float K = 0.65f;
    private float tableYaw;

    public BigTableRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(TableBlockEntity be) { return true; }

    @Override
    public int getViewDistance() { return 48; }

    @Override
    public void render(TableBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (!(be.getBlockState().getBlock() instanceof BigTableBlock block)) return;
        TableKind kind = block.kind;
        Direction f = be.getBlockState().getValue(BigTableBlock.FACING);
        // lumière prise au-dessus du plateau, au centre de la table
        int lit = light;
        if (be.getLevel() != null) {
            lit = net.minecraft.client.renderer.LevelRenderer.getLightColor(be.getLevel(),
                    block.cell(be.getBlockPos(), f, kind.width / 2, kind.depth / 2).above());
        }
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180 - f.toYRot()));
        ps.translate(-0.5 - kind.masterX, 0, 0.5);
        // repère local : 1 unité = 1 pixel, z vers le fond (= -Z monde)
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        // la table est dessinée sur 3 × 2 / 4 × 2 blocs puis agrandie à plat
        ps.scale(S, 1, S);
        tableYaw = 180 - f.toYRot();

        for (TableGeometry.Quad q : TableGeometry.of(kind)) {
            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(q.tex().loc()));
            emit(ps, vc, q.v(), q.nx(), q.ny(), q.nz(), q.color(), q.glow() ? LightTexture.FULL_BRIGHT : lit);
        }
        if (be instanceof BlackjackTableEntity bj) blackjack(bj, ps, buf, lit, pt);
        else if (be instanceof PokerTableEntity pk) poker(pk, ps, buf, lit, pt);
        else if (be instanceof fr.lapapeterie.casino.table.RouletteTableEntity rt) RouletteDraw.table(this, rt, ps, buf, lit, pt);
        for (int i = 0; i < kind.seats; i++) {
            float[] c = fr.lapapeterie.casino.table.TableBlockEntity.chair(kind, i);
            float mx = kind == fr.lapapeterie.casino.table.TableKind.BLACKJACK ? 24 : kind == fr.lapapeterie.casino.table.TableKind.ROULETTE ? c[0] : 32;
            chair(ps, buf, lit, c[0], c[1], (float) Math.atan2(c[0] - mx, -(c[1] - 16)));
        }
        ps.popPose();
    }

    private static void emit(PoseStack ps, VertexConsumer vc, float[] v, float nx, float ny, float nz, int color, int light) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        int a = color >>> 24, r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        for (int i = 0; i < 4; i++) {
            vc.vertex(m, v[i * 5], v[i * 5 + 1], -v[i * 5 + 2]).color(r, g, b, a).uv(v[i * 5 + 3], v[i * 5 + 4])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, -nz).endVertex();
        }
    }

    // --------------------------------------------------------------- chaises

    private static void chair(PoseStack ps, MultiBufferSource buf, int light, float x, float z, float yaw) {
        ps.pushPose();
        ps.translate(x, 0, -z);
        ps.scale(1 / S, 1, 1 / S);
        ps.mulPose(Axis.YP.rotation(yaw));
        for (TableGeometry.Quad q : TableGeometry.chair())
            emit(ps, buf.getBuffer(RenderType.entityCutoutNoCull(q.tex().loc())), q.v(), q.nx(), q.ny(), q.nz(), q.color(), light);
        ps.popPose();
    }

    // --------------------------------------------------------------- objets

    /** Carte posée à plat, centrée en (x, z), lisible depuis l'avant. -2 = dos, -1 = rien. */
    private void card(PoseStack ps, MultiBufferSource buf, int card, float x, float y, float z, int light) {
        card(ps, buf, card, x, y, z, 0, light);
    }

    private void card(PoseStack ps, MultiBufferSource buf, int card, float x, float y, float z, float yaw, int light) {
        if (card == -1) return;
        if (yaw != 0) {
            ps.pushPose();
            ps.translate(x, 0, -z);
            ps.mulPose(Axis.YP.rotationDegrees(-yaw));
            card(ps, buf, card, 0, y, 0, 0, light);
            ps.popPose();
            return;
        }
        int col = card < 0 ? 13 : card % 13, row = card < 0 ? 0 : card / 13;
        float u0 = col * 25 / 350f, u1 = (col + 1) * 25 / 350f, v0 = row * 32 / 128f, v1 = (row + 1) * 32 / 128f;
        float w = 2.6f * K, h = 3.4f * K; // demi-taille en pixels
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(CARDS));
        emit(ps, vc, new float[]{x - w, y, z + h, u0, v0, x - w, y, z - h, u0, v1, x + w, y, z - h, u1, v1, x + w, y, z + h, u1, v0},
                0, 1, 0, 0xFFFFFFFF, light);
    }

    private static final int[] CHIP_COLORS = {0xFFEBEBEB, 0xFFC82828, 0xFF285AC8, 0xFF28A03C, 0xFFF08C1E, 0xFF1E1E1E, 0xFF8C32B4, 0xFFE6BE28};

    /** Jetons posés : une pile ronde par valeur (décomposition en plus gros jetons), à la couleur des vrais jetons. */
    private void chips(PoseStack ps, MultiBufferSource buf, long amount, float x, float y, float z, int light) {
        chips(ps, buf, amount, null, x, y, z, light);
    }

    /** @param exact nombre de jetons de chaque valeur vraiment posés (null = décomposition en gros jetons) */
    private void chips(PoseStack ps, MultiBufferSource buf, long amount, int[] exact, float x, float y, float z, int light) {
        if (amount <= 0) return;
        int[] v = CasinoMod.VALUES;
        java.util.List<int[]> stacks = new java.util.ArrayList<>();
        long rest = amount;
        if (exact != null) {
            long sum = 0;
            for (int i = 0; i < v.length && i < exact.length; i++) sum += (long) exact[i] * v[i];
            if (sum == amount) {
                for (int i = v.length - 1; i >= 0; i--) if (exact[i] > 0) stacks.add(new int[]{i, Math.min(exact[i], 12)});
                rest = 0;
            }
        }
        for (int i = v.length - 1; i >= 0 && rest > 0; i--) {
            long n = rest / v[i];
            rest -= n * v[i];
            if (n > 0) stacks.add(new int[]{i, (int) Math.min(n, 12)});
        }
        float r = 1.5f * K * 1.4f, gap = r * 2.15f;
        float x0 = x - (stacks.size() - 1) * gap / 2;
        for (int k = 0; k < stacks.size(); k++) {
            int idx = stacks.get(k)[0], n = stacks.get(k)[1];
            chipStack(ps, buf, idx, n, x0 + k * gap, y, z, r, light);
        }
    }

    void chipStack(PoseStack ps, MultiBufferSource buf, int idx, int n, float cx, float y, float cz, float r, int light) {
        float t = 0.4f; // épaisseur d'un jeton
        float yt = y + n * t;
        int col = CHIP_COLORS[idx];
        int dark = 0xFF000000 | ((col >> 16 & 255) * 3 / 4) << 16 | ((col >> 8 & 255) * 3 / 4) << 8 | (col & 255) * 3 / 4;
        VertexConsumer side = buf.getBuffer(RenderType.entityCutoutNoCull(TableGeometry.WHITE.loc()));
        int seg = 16;
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            float x0 = cx + (float) Math.cos(a0) * r, z0 = cz + (float) Math.sin(a0) * r;
            float x1 = cx + (float) Math.cos(a1) * r, z1 = cz + (float) Math.sin(a1) * r;
            float nx = (float) Math.cos((a0 + a1) / 2), nz = (float) Math.sin((a0 + a1) / 2);
            for (int c = 0; c < n; c++) {
                float yb = y + c * t, yc = yb + t;
                // liseré blanc sur un segment sur deux, comme les rayures des jetons
                int color = (i % 4 == 0) ? 0xFFF0F0F0 : (c % 2 == 0 ? col : dark);
                emit(ps, side, new float[]{x0, yc, z0, 0, 0, x0, yb, z0, 0, 1, x1, yb, z1, 1, 1, x1, yc, z1, 1, 0}, nx, 0, nz, color, light);
            }
        }
        // dessus : la face du jeton (texture ronde)
        VertexConsumer top = buf.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation(CasinoMod.MODID,
                "textures/item/jeton_" + CasinoMod.VALUES[idx] + ".png")));
        float q = r * 1.02f;
        emit(ps, top, new float[]{cx - q, yt + 0.01f, cz + q, 0, 0, cx - q, yt + 0.01f, cz - q, 0, 1, cx + q, yt + 0.01f, cz - q, 1, 1, cx + q, yt + 0.01f, cz + q, 1, 0}, 0, 1, 0, 0xFFFFFFFF, light);
    }

    /** Texte imprimé sur le tapis, lisible depuis l'avant. */
    private void text(PoseStack ps, MultiBufferSource buf, String s, float x, float y, float z, float scale, int color, int light) {
        ps.pushPose();
        ps.translate(x, y, -z);
        ps.mulPose(Axis.XP.rotationDegrees(-90));
        ps.scale(scale, -scale, scale);
        ps.mulPose(Axis.XP.rotationDegrees(180));
        ps.scale(1, -1, 1);
        float w = font.width(s);
        font.drawInBatch(s, -w / 2, -4, color, false, ps.last().pose(), buf, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        ps.popPose();
    }

    // --------------------------------------------------------------- blackjack

    public static float[] bjSeat(int i) {
        double a = Math.toRadians(150 - 40 * i);
        return new float[]{(float) (24 + 0.62 * 24 * Math.cos(a)), (float) (32 - 0.7 * 31 * Math.sin(a))};
    }

    /** Suivi côté client de l'arrivée des cartes, pour les animer. */
    private static final class Track {
        final int[] sizes = new int[7];
        final long[][] at = new long[7][16];
        long revealAt = -1000, lastDeal = -1000, payAt = -1000;
        int lastHand = -1, lastIndex;
        boolean wasHidden = true, init;
        int lastPhase = -1;
        int hand = Integer.MIN_VALUE;
    }

    private static final Map<BlockPos, Track> TRACKS = new HashMap<>();
    private static final float SHOE_X = 37, SHOE_Z = 28;
    private static final float DEALER_X = 24, DEALER_Z = 32 + 4.6f / S;

    private static List<Integer> handOf(BlackjackTableEntity t, int h) { return h == 0 ? t.dealer : t.seats[h - 1].hand; }

    private static Track track(BlackjackTableEntity t, long now) {
        Track tr = TRACKS.computeIfAbsent(t.getBlockPos().immutable(), k -> new Track());
        for (int h = 0; h < 5; h++) {
            int n = Math.min(16, handOf(t, h).size());
            if (n > tr.sizes[h]) {
                for (int i = tr.sizes[h]; i < n; i++) {
                    long when = tr.init ? Math.max(now, tr.lastDeal + 4) : now - 1000;
                    tr.at[h][i] = when;
                    if (tr.init) { tr.lastDeal = when; tr.lastHand = h; tr.lastIndex = i; }
                }
            }
            tr.sizes[h] = n;
        }
        if (tr.wasHidden && !t.dealerHidden && tr.init) tr.revealAt = now;
        tr.wasHidden = t.dealerHidden;
        if (t.phase == BlackjackTableEntity.RESULTS && tr.lastPhase != BlackjackTableEntity.RESULTS && tr.init) tr.payAt = now;
        tr.lastPhase = t.phase;
        tr.init = true;
        return tr;
    }

    /** Position posée d'une carte : main h (0 = croupier), rang i. {x, z, angle°}. */
    private static float[] slot(BlackjackTableEntity t, int h, int i) {
        if (h == 0) {
            int n = t.dealer.size();
            return new float[]{24 - (n - 1) * 3f + i * 6f, 26.5f, 0};
        }
        // cartes ramenées vers le centre de la table, en éventail perpendiculaire au joueur
        float[] p = bjSeat(h - 1);
        float dx = 24 - p[0], dz = 30 - p[1];
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        dx /= len; dz /= len;
        int n = Math.max(1, t.seats[h - 1].hand.size());
        float off = (i - (n - 1) / 2f) * 1.9f;
        float bx = p[0] + dx * 5.5f + dz * off, bz = p[1] + dz * 5.5f - dx * off;
        double ang = Math.atan2(p[0] - 24, 30 - p[1]);
        return new float[]{bx, bz, (float) Math.toDegrees(ang)};
    }

    private void blackjack(BlackjackTableEntity t, PoseStack ps, MultiBufferSource buf, int light, float pt) {
        Level level = t.getLevel();
        long gt = level == null ? 0 : level.getGameTime();
        float now = gt + pt;
        Track tr = track(t, gt);
        text(ps, buf, "BLACKJACK", 24, 13.02f, 19.5f, 0.32f, 0xE8C060, light);
        text(ps, buf, "PAIE 3 CONTRE 2", 24, 13.02f, 16.8f, 0.2f, 0xE8C060, light);
        text(ps, buf, "Le croupier tire à 16, reste à 17", 24, 13.02f, 14.6f, 0.13f, 0xC8D8C0, light);

        float dealDur = DealerDraw.dealDuration();
        float flyStart = dealDur * 0.3f, flyEnd = dealDur * 0.7f;
        // sabot : pile de dos de cartes
        for (int k = 0; k < 4; k++) card(ps, buf, -2, SHOE_X, 13.1f + k * 0.35f, SHOE_Z, 0, light);
        for (int h = 0; h < 5; h++) {
            List<Integer> hand = handOf(t, h);
            for (int i = 0; i < hand.size() && i < 16; i++) {
                int c = hand.get(i);
                if (h == 0 && c < 0) c = -2;
                float[] s = slot(t, h, i);
                float age = now - tr.at[h][i];
                if (age < flyStart) continue; // encore dans la main du croupier
                float y = 13.08f + i * 0.01f;
                if (age < flyEnd) {
                    float k = (age - flyStart) / (flyEnd - flyStart);
                    float e = k * k * (3 - 2 * k);
                    float x = SHOE_X + (s[0] - SHOE_X) * e, z = SHOE_Z + (s[1] - SHOE_Z) * e;
                    float lift = (float) Math.sin(Math.PI * k) * 3f;
                    float flip = h == 0 && i == 1 ? 0 : Math.max(0, (k - 0.4f) / 0.6f);
                    cardFlip(ps, buf, c, x, y + 0.3f + lift, z, s[2] * e, flip, light);
                } else if (h == 0 && i == 1 && now - tr.revealAt < 8) {
                    cardFlip(ps, buf, c, s[0], y + 1.2f, s[1], 0, (now - tr.revealAt) / 8f, light);
                } else {
                    card(ps, buf, c, s[0], y, s[1], s[2], light);
                }
            }
        }
        for (int i = 0; i < t.seats.length; i++) {
            BlackjackTableEntity.Seat s = t.seats[i];
            float[] p = bjSeat(i);
            ring(ps, buf, p[0], p[1] - 1.5f, light, s.id != null);
            if (s.id == null) continue;
            chips(ps, buf, s.bet, s.chips, p[0], 13.05f, p[1] - 1.5f, light);
        }

        // croupier : geste en cours
        int gesture = 0; float gtime = 0, bearing = 0;
        if (now - tr.lastDeal < dealDur && tr.lastHand >= 0) {
            gesture = 1; gtime = now - tr.lastDeal;
            float[] s = slot(t, tr.lastHand, Math.min(tr.lastIndex, Math.max(0, handOf(t, tr.lastHand).size() - 1)));
            bearing = (float) Math.atan2(s[0] - DEALER_X, DEALER_Z - s[1]);
        } else if (now - tr.revealAt < DealerDraw.flipDuration()) {
            gesture = 2; gtime = now - tr.revealAt;
        } else if (now - tr.payAt < 30) {
            gesture = 3; gtime = now - tr.payAt;
        }
        ps.pushPose();
        ps.translate(DEALER_X, 0, -DEALER_Z);
        ps.scale(16 / S, 16, 16 / S);
        try {
            DealerDraw.render(ps, buf, light, now, gesture, gtime, bearing);
        } catch (Throwable ignored) {
            // MineVegas absent ou incompatible : table sans croupier
        }
        ps.popPose();

        // étiquettes flottantes
        Minecraft mc = Minecraft.getInstance();
        long left = t.deadline == 0 ? -1 : Math.max(0, t.deadline - gt);
        String status = switch (t.phase) {
            case BlackjackTableEntity.BETTING -> t.deadline == 0 ? "§eFaites vos jeux" : "§eDistribution dans " + (left / 20 + 1) + " s";
            case BlackjackTableEntity.DEALING -> "§eDistribution…";
            case BlackjackTableEntity.PLAYING -> "§eAu tour de " + (t.turn >= 0 ? t.seats[t.turn].name : "?") + " §7(" + (left / 20 + 1) + " s)";
            case BlackjackTableEntity.DEALER -> "§eLe croupier joue";
            default -> "§eRésultats";
        };
        for (int i = 0; i < t.seats.length; i++) {
            BlackjackTableEntity.Seat s = t.seats[i];
            if (s.id == null) continue;
            float[] p = bjSeat(i);
            boolean turn = t.phase == BlackjackTableEntity.PLAYING && t.turn == i;
            String l1 = (turn ? "§a▶ " : "§f") + s.name;
            String l2 = s.bet > 0 ? "§6" + s.bet + " €" + (s.hand.isEmpty() ? "" : " §f• " + BlackjackTableEntity.value(s.hand)) : "§7Pas de mise";
            if (!s.result.isEmpty()) l2 = (s.result.startsWith("Perdu") ? "§c" : s.result.startsWith("Égalité") ? "§7" : "§a") + s.result;
        }
    }

    /** Texte toujours tourné vers la caméra, comme un nom de joueur. */
    void label(PoseStack ps, MultiBufferSource buf, Minecraft mc, float x, float y, float z, String s) {
        ps.pushPose();
        ps.translate(x, y, -z);
        ps.scale(1 / S, 1, 1 / S);
        ps.mulPose(Axis.YP.rotationDegrees(-tableYaw));
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        ps.scale(-0.4f, -0.4f, 0.4f);
        float w = font.width(s);
        font.drawInBatch(s, -w / 2, 0, 0xFFFFFFFF, false, ps.last().pose(), buf, Font.DisplayMode.SEE_THROUGH, 0x60000000, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    /** Carte en vol qui se retourne : flip 0 = dos visible, 1 = face visible. */
    private void cardFlip(PoseStack ps, MultiBufferSource buf, int c, float x, float y, float z, float yaw, float flip, int light) {
        flip = Math.max(0, Math.min(1, flip));
        double a = Math.PI * flip;
        float cos = (float) Math.cos(a);
        ps.pushPose();
        ps.translate(x, y, -z);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.scale(Math.abs(cos) < 0.05f ? 0.05f : Math.abs(cos), 1, 1);
        card(ps, buf, cos > 0 ? -2 : c, 0, 0, 0, 0, light);
        ps.popPose();
    }

    private void ring(PoseStack ps, MultiBufferSource buf, float x, float z, int light, boolean taken) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(TableGeometry.GOLD.loc()));
        int col = taken ? 0xFFFFE08A : 0xFFB08A40;
        float r = 2.6f, w = 0.35f, y = 13.03f;
        emit(ps, vc, new float[]{x - r, y, z - r, 0, 0, x - r, y, z - r + w, 0, 1, x + r, y, z - r + w, 1, 1, x + r, y, z - r, 1, 0}, 0, 1, 0, col, light);
        emit(ps, vc, new float[]{x - r, y, z + r - w, 0, 0, x - r, y, z + r, 0, 1, x + r, y, z + r, 1, 1, x + r, y, z + r - w, 1, 0}, 0, 1, 0, col, light);
        emit(ps, vc, new float[]{x - r, y, z - r, 0, 0, x - r, y, z + r, 0, 1, x - r + w, y, z + r, 1, 1, x - r + w, y, z - r, 1, 0}, 0, 1, 0, col, light);
        emit(ps, vc, new float[]{x + r - w, y, z - r, 0, 0, x + r - w, y, z + r, 0, 1, x + r, y, z + r, 1, 1, x + r, y, z - r, 1, 0}, 0, 1, 0, col, light);
    }

    // ------------------------------------------------------------------- poker

    public static float[] pokerSeat(int i) {
        float[][] s = {{14, 7}, {32, 6}, {50, 7}, {50, 25}, {32, 26}, {14, 25}};
        return s[i];
    }

    private static final Map<BlockPos, Track> POKER_TRACKS = new HashMap<>();
    private static final float PK_DEALER_X = -4.6f / S, PK_DEALER_Z = 16, PK_SHOE_X = 6, PK_SHOE_Z = 22;

    /** Cartes visibles d'une « main » de poker : 0 = tableau, 1..6 = cartes fermées des sièges. */
    private static int[] pokerHand(PokerTableEntity t, int h) {
        if (h == 0) return t.board.stream().mapToInt(Integer::intValue).toArray();
        PokerTableEntity.Seat s = t.seats[h - 1];
        if (!s.inHand) return new int[0];
        int[] mine = me(s) ? ClientHooks.holeFor(t.getBlockPos(), t.handId) : null;
        int[] hole = s.hole[0] >= 0 ? s.hole : mine != null ? mine : s.hole;
        int n = hole[0] == -1 ? 0 : hole[1] == -1 ? 1 : 2;
        return java.util.Arrays.copyOf(hole, n);
    }

    private static boolean me(PokerTableEntity.Seat s) {
        var p = Minecraft.getInstance().player;
        return p != null && p.getUUID().equals(s.id);
    }

    private static Track pokerTrack(PokerTableEntity t, long now) {
        Track tr = POKER_TRACKS.computeIfAbsent(t.getBlockPos().immutable(), k -> new Track());
        if (tr.hand != t.handId) { java.util.Arrays.fill(tr.sizes, 0); tr.hand = t.handId; }
        // ordre de distribution : cartes fermées tour par tour en partant du bouton, puis le tableau
        for (int round = 0; round < 2; round++) {
            for (int k = 1; k <= 6; k++) {
                int h = 1 + Math.floorMod(t.button + k, 6);
                step(tr, h, pokerHand(t, h).length, round, now);
            }
        }
        int nb = t.board.size();
        for (int i = 0; i < nb; i++) step(tr, 0, nb, i, now);
        for (int h = 0; h < 7; h++) tr.sizes[h] = Math.min(16, pokerHand(t, h).length);
        if (t.phase == PokerTableEntity.SHOWDOWN && tr.lastPhase != PokerTableEntity.SHOWDOWN && tr.init) tr.payAt = now;
        tr.lastPhase = t.phase;
        tr.init = true;
        return tr;
    }

    private static void step(Track tr, int h, int n, int i, long now) {
        if (i >= n || i < tr.sizes[h] || i >= 16) return;
        if (i == 0 && n < tr.sizes[h]) return;
        long when = tr.init ? Math.max(now, tr.lastDeal + 5) : now - 1000;
        tr.at[h][i] = when;
        if (tr.init) { tr.lastDeal = when; tr.lastHand = h; tr.lastIndex = i; }
        tr.sizes[h] = i + 1;
    }

    /** Position posée d'une carte de poker {x, z, angle°}. */
    private static float[] pokerSlot(int h, int i) {
        if (h == 0) return new float[]{32 - 12 + i * 6f, 16, 0};
        float[] p = pokerSeat(h - 1);
        return new float[]{p[0] - 1.6f + i * 3.2f, p[1], p[1] < 16 ? 180 : 0};
    }

    private void poker(PokerTableEntity t, PoseStack ps, MultiBufferSource buf, int light, float pt) {
        Level level = t.getLevel();
        long gt = level == null ? 0 : level.getGameTime();
        float now = gt + pt;
        // mains plus petites qu'avant (nouvelle donne) : on repart de zéro
        Track tr0 = POKER_TRACKS.get(t.getBlockPos());
        if (tr0 != null && (t.board.size() < tr0.sizes[0] || t.phase == PokerTableEntity.PREFLOP && tr0.lastPhase == PokerTableEntity.SHOWDOWN)) {
            for (int h = 0; h < 7; h++) if (pokerHand(t, h).length < tr0.sizes[h] || h == 0) tr0.sizes[h] = Math.min(tr0.sizes[h], pokerHand(t, h).length);
        }
        Track tr = pokerTrack(t, gt);
        text(ps, buf, "TEXAS HOLD'EM", 32, 13.02f, 21.5f, 0.3f, 0xC070FF, LightTexture.FULL_BRIGHT);
        float dealDur = DealerDraw.dealDuration();
        float flyStart = dealDur * 0.3f, flyEnd = dealDur * 0.7f;
        for (int k = 0; k < 4; k++) card(ps, buf, -2, PK_SHOE_X, 13.1f + k * 0.35f, PK_SHOE_Z, 90, light);
        for (int h = 0; h < 7; h++) {
            int[] hand = pokerHand(t, h);
            for (int i = 0; i < hand.length && i < 16; i++) {
                int c = hand[i];
                float[] s = pokerSlot(h, i);
                float age = now - tr.at[h][i];
                if (age < flyStart) continue;
                float y = 13.06f + i * 0.01f;
                if (age < flyEnd) {
                    float k = (age - flyStart) / (flyEnd - flyStart);
                    float e = k * k * (3 - 2 * k);
                    float x = PK_SHOE_X + (s[0] - PK_SHOE_X) * e, z = PK_SHOE_Z + (s[1] - PK_SHOE_Z) * e;
                    float lift = (float) Math.sin(Math.PI * k) * 3f;
                    float flip = h == 0 ? Math.max(0, (k - 0.4f) / 0.6f) : 0;
                    cardFlip(ps, buf, h == 0 ? c : -2, x, y + 0.3f + lift, z, s[2] * e, flip, light);
                } else {
                    card(ps, buf, h == 0 || c >= 0 ? c : -2, s[0], y, s[1], s[2], light);
                }
            }
        }
        chips(ps, buf, t.pot() - betsOnTable(t), 32, 13.05f, 11.5f, light);
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < t.seats.length; i++) {
            PokerTableEntity.Seat s = t.seats[i];
            if (s.id == null) continue;
            float[] p = pokerSeat(i);
            float toward = p[1] < 16 ? 1 : -1;
            chips(ps, buf, s.bet, p[0] + 5, 13.05f, p[1] + toward * 3, light);
            if (i == t.button && t.phase != PokerTableEntity.WAIT) {
                VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(TableGeometry.WHITE.loc()));
                float x = p[0] - 6, z = p[1] + toward * 2, r = 1.1f, y = 13.4f;
                emit(ps, vc, new float[]{x - r, y, z - r, 0, 0, x - r, y, z + r, 0, 1, x + r, y, z + r, 1, 1, x + r, y, z - r, 1, 0}, 0, 1, 0, 0xFFFFFFFF, light);
            }
            boolean turn = t.toAct == i && t.phase >= PokerTableEntity.PREFLOP && t.phase <= PokerTableEntity.RIVER;
        }
        // croupier, au bout de la table : il distribue mais ne joue pas
        int gesture = 0; float gtime = 0, bearing = 0;
        if (now - tr.lastDeal < dealDur && tr.lastHand >= 0) {
            gesture = 1; gtime = now - tr.lastDeal;
            float[] s = pokerSlot(tr.lastHand, tr.lastIndex);
            bearing = (float) Math.atan2(s[1] - PK_DEALER_Z, s[0] - PK_DEALER_X);
        } else if (now - tr.payAt < 30) {
            gesture = 3; gtime = now - tr.payAt;
        }
        ps.pushPose();
        ps.translate(PK_DEALER_X, 0, -PK_DEALER_Z);
        ps.scale(1 / S, 1, 1 / S);
        ps.mulPose(Axis.YP.rotationDegrees(90));
        ps.scale(16, 16, 16);
        try {
            DealerDraw.render(ps, buf, light, now, gesture, gtime, bearing);
        } catch (Throwable ignored) {
        }
        ps.popPose();
    }

    private static long betsOnTable(PokerTableEntity t) {
        long b = 0;
        for (PokerTableEntity.Seat s : t.seats) b += s.bet;
        return b;
    }
}
