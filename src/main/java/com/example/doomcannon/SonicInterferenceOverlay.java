package com.example.doomcannon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

@Mod.EventBusSubscriber(modid = DoomCannonMod.MODID, value = Dist.CLIENT)
public class SonicInterferenceOverlay {
    private static int remainingTicks = 0;
    private static int maxTicks = 100;
    private static float peakIntensity = 1.0f;
    private static final String[] SYMBOLS = {"0", "1", "#", "%", "@", "&", "░", "▒", "▓", "§", "!", "/", "X"};
    private static final Random RAND = new Random();

    public static void trigger(int durationTicks, float intensity) {
        maxTicks = durationTicks;
        remainingTicks = durationTicks;
        peakIntensity = intensity;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && remainingTicks > 0) {
            remainingTicks--;
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiOverlayEvent.Post event) {
        if (remainingTicks <= 0) return;

        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        GuiGraphics graphics = event.getGuiGraphics();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        float progress = (float) remainingTicks / (float) maxTicks;
        float currentStrength = progress * peakIntensity;

        int symbolCount = (int) (18 + currentStrength * 95);
        int alpha = Math.min(255, Math.max(40, (int) (currentStrength * 245)));

        for (int i = 0; i < symbolCount; i++) {
            int x = RAND.nextInt(width);
            int y = RAND.nextInt(height);

            double normX = Math.abs((x - width / 2.0) / (width / 2.0));
            double normY = Math.abs((y - height / 2.0) / (height / 2.0));
            double edgeDist = Math.max(normX, normY);
            if (edgeDist < (0.58 - currentStrength * 0.18)) continue;

            String sym = SYMBOLS[RAND.nextInt(SYMBOLS.length)];
            int baseColor = RAND.nextBoolean() ? 0x00FF66 : 0xE8FFF0;
            int color = (alpha << 24) | baseColor;

            graphics.drawString(font, sym, x, y, color, false);
        }

        int scanlines = (int) (currentStrength * 8);
        for (int s = 0; s < scanlines; s++) {
            int lineY = RAND.nextInt(height);
            int lineX = RAND.nextInt(width);
            int lineW = 20 + RAND.nextInt(80);
            int lineAlpha = (int) (currentStrength * 90);
            int lineColor = (lineAlpha << 24) | (RAND.nextBoolean() ? 0x00FF66 : 0xFFFFFF);
            graphics.fill(lineX, lineY, Math.min(width, lineX + lineW), lineY + 1, lineColor);
        }
    }
}
