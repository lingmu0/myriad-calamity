package net.xuwu.myriadcalamity.client;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.xuwu.myriadcalamity.MyriadCalamity;
import com.mojang.blaze3d.systems.RenderSystem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

@EventBusSubscriber(modid = MyriadCalamity.ID, value = Dist.CLIENT)
public final class AnimatedBossBars {
    private static final int WIDTH = 182;
    private static final long ENTRY_MILLIS = 580;
    private static final long REAPPEAR_MILLIS = 1500;
    private static final Map<UUID, Arrival> arrivals = new HashMap<>();
    private static WeakReference<ClientLevel> currentLevel = new WeakReference<>(null);
    private static final ResourceLocation[][] COLORS = sprites(BossEvent.BossBarColor.values());
    private static final ResourceLocation[][] NOTCHES = sprites(BossEvent.BossBarOverlay.values());

    private AnimatedBossBars() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void animate(CustomizeGuiOverlayEvent.BossEventProgress event) {
        BossEvent bar = event.getBossEvent();
        if (!(bar.getName().getContents() instanceof TranslatableContents title)
                || !isMyriadTitle(title.getKey())) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        if (currentLevel.get() != minecraft.level) {
            currentLevel = new WeakReference<>(minecraft.level);
            arrivals.clear();
        }
        long now = System.nanoTime() / 1_000_000L;
        arrivals.values().removeIf(entry -> now - entry.lastSeen > REAPPEAR_MILLIS);
        Arrival entry = arrivals.computeIfAbsent(bar.getId(), ignored -> new Arrival(now));
        entry.lastSeen = now;

        float elapsed = (now - entry.start) / 1000.0F;
        float t = Math.min(1.0F, (now - entry.start) / (float)ENTRY_MILLIS);
        float remaining = 1.0F - t;
        float slide = -(event.getY() + 8.0F) * remaining * remaining * remaining;
        int x = event.getX(), y = event.getY();
        GuiGraphics graphics = event.getGuiGraphics();

        event.setCanceled(true);
        graphics.pose().pushPose();
        try {
            float dx = Mth.sin(elapsed * 12.0F) * 0.65F;
            float dy = Mth.sin(elapsed * 9.5F + 1.0F) * 0.45F;
            graphics.pose().translate(dx, slide + dy, 0.0F);
            drawBar(graphics, bar, x, y, WIDTH, false);
            int filled = Mth.lerpDiscrete(Mth.clamp(bar.getProgress(), 0.0F, 1.0F), 0, WIDTH);
            if (filled > 0) drawBar(graphics, bar, x, y, filled, true);
        } finally {
            graphics.pose().popPose();
        }

        Font font = minecraft.font;
        String name = bar.getName().getString();
        int textX = x + (WIDTH - font.width(name)) / 2;
        int glyphIndex = 0;
        for (int offset = 0; offset < name.length();) {
            int next = offset + Character.charCount(name.codePointAt(offset));
            String glyph = name.substring(offset, next);
            float wave = Mth.sin(elapsed * 7.5F - glyphIndex * 0.64F) * 0.85F;
            float shade = 0.5F + 0.5F * Mth.sin(elapsed * 4.2F - glyphIndex * 0.43F);
            int color = titleColor(bar.getColor(), shade);
            graphics.pose().pushPose();
            try {
                graphics.pose().translate(0.0F, slide + wave, 0.0F);
                graphics.drawString(font, glyph, textX, y - 9, color, true);
            } finally {
                graphics.pose().popPose();
            }
            textX += font.width(glyph);
            offset = next;
            glyphIndex++;
        }
    }

    private static int titleColor(BossEvent.BossBarColor color, float shade) {
        float hue = switch (color) {
            case PINK -> 0.91F;
            case BLUE -> 0.60F;
            case RED -> 0.0F;
            case GREEN -> 0.31F;
            case YELLOW -> 0.14F;
            case PURPLE -> 0.77F;
            case WHITE -> 0.0F;
        };
        float saturation = color == BossEvent.BossBarColor.WHITE ? 0.0F : Mth.lerp(shade, 0.60F, 0.24F);
        return 0xFF000000 | Mth.hsvToRgb(hue, saturation, Mth.lerp(shade, 0.84F, 1.0F));
    }

    private static boolean isMyriadTitle(String key) {
        return key.startsWith("boss.myriad_calamity.")
            || key.equals("entity.myriad_calamity.cogwork_dancer");
    }

    private static void drawBar(GuiGraphics graphics, BossEvent bar, int x, int y, int width, boolean progress) {
        int layer = progress ? 1 : 0;
        RenderSystem.enableBlend();
        try {
            graphics.blitSprite(COLORS[bar.getColor().ordinal()][layer], WIDTH, 5, 0, 0, x, y, width, 5);
            if (bar.getOverlay() != BossEvent.BossBarOverlay.PROGRESS) {
                graphics.blitSprite(NOTCHES[bar.getOverlay().ordinal()][layer], WIDTH, 5, 0, 0, x, y, width, 5);
            }
        } finally {
            RenderSystem.disableBlend();
        }
    }

    private static ResourceLocation[][] sprites(Enum<?>[] styles) {
        ResourceLocation[][] sprites = new ResourceLocation[styles.length][2];
        for (Enum<?> style : styles) {
            String path = "boss_bar/" + style.name().toLowerCase(java.util.Locale.ROOT);
            sprites[style.ordinal()][0] = ResourceLocation.withDefaultNamespace(path + "_background");
            sprites[style.ordinal()][1] = ResourceLocation.withDefaultNamespace(path + "_progress");
        }
        return sprites;
    }

    private static final class Arrival {
        final long start;
        long lastSeen;

        Arrival(long now) {
            start = now;
            lastSeen = now;
        }
    }
}
