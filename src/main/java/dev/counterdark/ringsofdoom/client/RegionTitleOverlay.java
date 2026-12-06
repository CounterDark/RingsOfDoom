package dev.counterdark.ringsofdoom.client;

import org.jspecify.annotations.Nullable;

import dev.counterdark.ringsofdoom.RingsOfDoom;
import dev.counterdark.ringsofdoom.network.RegionTitlePayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Region title at the top centre of the screen (DESIGN §3.3): the region name, and below it the ring and the
 * average monster level. Fades in, stays, fades out. Pushed down below any boss bars.
 *
 * <p>A GUI layer is a callback the HUD calls every frame, in a fixed order with the vanilla layers.
 * See https://docs.neoforged.net/docs/gui/screens (GUI layers section)
 */
public final class RegionTitleOverlay {
    private RegionTitleOverlay() {}

    public static final Identifier LAYER_ID = Identifier.fromNamespaceAndPath(RingsOfDoom.MODID, "region_title");

    private static final long FADE_IN_MS = 300;
    private static final long FADE_OUT_MS = 800;
    private static final float NAME_SCALE = 1.5f;
    private static final int TOP_MARGIN = 8;
    private static final int NAME_COLOR = 0xF2C46B;   // warm gold
    private static final int DETAIL_COLOR = 0xC8C8C8; // light grey
    private static final int LINE_COLOR = 0xF2C46B;

    /** What is shown and since when; replaced by each new payload. Client main thread only. */
    private record Shown(Component name, Component details, long startMs) {}

    private static @Nullable Shown shown;
    /** Lowest Y used by boss bars in the current frame (0 = none), measured while the boss layer draws. */
    private static int bossBarsBottom;

    // --- Registration (called from RingsOfDoomClient) ---

    /** Mod bus: draw right after the boss bars, so we know how far down they reach. */
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, LAYER_ID, RegionTitleOverlay::render);
    }

    /** Game bus: fired for every boss bar drawn this frame. */
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        bossBarsBottom = Math.max(bossBarsBottom, event.getY() + event.getIncrement());
    }

    /** Payload handler, runs on the client main thread. */
    public static void handle(RegionTitlePayload payload, IPayloadContext context) {
        if (!ClientConfig.REGION_TITLE_ENABLED.getAsBoolean()) return;
        Component details = Component.translatable("ringsofdoom.region_title.details", payload.ring(), payload.averageLevel());
        shown = new Shown(payload.regionName(), details, Util.getMillis());
    }

    public static void clear() {
        shown = null;
    }

    // --- Rendering ---

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        int bossBottom = bossBarsBottom;
        bossBarsBottom = 0; // measured again next frame
        Shown current = shown;
        Minecraft mc = Minecraft.getInstance();
        if (current == null || mc.options.hideGui) return;

        float alpha = alpha(Util.getMillis() - current.startMs());
        if (alpha <= 0) {
            shown = null;
            return;
        }
        int a = (int) (alpha * 255);
        if (a < 8) return; // nearly invisible; very low alpha text can render badly

        Font font = mc.font;
        int centerX = graphics.guiWidth() / 2;
        int top = bossBottom > 0 ? bossBottom + 4 : TOP_MARGIN;

        int nameWidth = Mth.ceil(font.width(current.name()) * NAME_SCALE);
        int nameHeight = Mth.ceil(font.lineHeight * NAME_SCALE);
        int detailsWidth = font.width(current.details());
        int lineY = top + nameHeight + 2;
        int detailsY = lineY + 4;
        int bottom = detailsY + font.lineHeight + 3;
        int halfWidth = Math.max(nameWidth, detailsWidth) / 2 + 12;

        // Soft dark band behind the text: transparent at the edges, darker in the middle (two horizontal gradients
        // are not available, so draw a solid core with faded side strips).
        int band = ARGB.color((int) (a * 0.45f), 0x000000);
        int edge = ARGB.color((int) (a * 0.2f), 0x000000);
        graphics.fill(centerX - halfWidth, top - 4, centerX + halfWidth, bottom, band);
        graphics.fill(centerX - halfWidth - 6, top - 4, centerX - halfWidth, bottom, edge);
        graphics.fill(centerX + halfWidth, top - 4, centerX + halfWidth + 6, bottom, edge);

        // Region name, scaled up.
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, top);
        graphics.pose().scale(NAME_SCALE, NAME_SCALE);
        graphics.centeredText(font, current.name(), 0, 0, ARGB.color(a, NAME_COLOR));
        graphics.pose().popMatrix();

        // Thin divider, then "Ring N · Lv ~X".
        int lineHalf = Math.max(nameWidth, detailsWidth) / 2 + 4;
        graphics.horizontalLine(centerX - lineHalf, centerX + lineHalf, lineY, ARGB.color((int) (a * 0.6f), LINE_COLOR));
        graphics.centeredText(font, current.details(), centerX, detailsY, ARGB.color(a, DETAIL_COLOR));
    }

    /** 0..1 opacity for the time since the title appeared. */
    private static float alpha(long elapsedMs) {
        long stayMs = (long) (ClientConfig.REGION_TITLE_SECONDS.getAsDouble() * 1000);
        if (elapsedMs < FADE_IN_MS) return elapsedMs / (float) FADE_IN_MS;
        if (elapsedMs < FADE_IN_MS + stayMs) return 1f;
        long fadeOut = elapsedMs - FADE_IN_MS - stayMs;
        return fadeOut < FADE_OUT_MS ? 1f - fadeOut / (float) FADE_OUT_MS : 0f;
    }
}
