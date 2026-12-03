package com.dinocraft.client.gui;

import com.dinocraft.entity.vehicle.GyrosphereEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GyrosphereDashboardScreen extends Screen {
    private final GyrosphereEntity gyro;

    public GyrosphereDashboardScreen(GyrosphereEntity gyro) {
        super(Component.literal("Panel Sterowania Kuli Żyroskopowej"));
        this.gyro = gyro;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        // 4 Przyciski Prędkości
        this.addRenderableWidget(Button.builder(Component.literal("1. Zwiedzanie (1x)"), b -> this.gyro.setSpeedMode(0))
                .bounds(cx - 115, cy - 45, 110, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("2. Normalny (2x)"), b -> this.gyro.setSpeedMode(1))
                .bounds(cx + 5, cy - 45, 110, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("3. Ewakuacja (3.5x)"), b -> this.gyro.setSpeedMode(2))
                .bounds(cx - 115, cy - 20, 110, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("4. TURBO (6x!)"), b -> this.gyro.setSpeedMode(3))
                .bounds(cx + 5, cy - 20, 110, 20).build());

        // Funkcje dodatkowe Tablicy Rozdzielczej
        this.addRenderableWidget(Button.builder(Component.literal("Reflektory / Noktowizja"), b -> this.gyro.toggleLights())
                .bounds(cx - 115, cy + 12, 230, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("IMPULS ODSTRASZAJĄCY DINOZAURY"), b -> {
            this.gyro.triggerRepelPulse();
            this.onClose();
        }).bounds(cx - 115, cy + 37, 230, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Zamknij Panel"), b -> this.onClose())
                .bounds(cx - 55, cy + 68, 110, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int left = this.width / 2 - 130;
        int top = this.height / 2 - 90;
        int right = this.width / 2 + 130;
        int bottom = this.height / 2 + 95;

        // Niebiesko-czarny futurystyczny ekran jak w Jurassic World!
        g.fill(left - 2, top - 2, right + 2, bottom + 2, 0xFF1E90FF);
        g.fill(left, top, right, bottom, 0xFF071324);

        String[] modeNames = {"§aZWIEDZANIE (1x)", "§bNORMALNY (2x)", "§eEWAKUACJA (3.5x)", "§c§lMEGA TURBO (6x)"};
        g.drawCenteredString(this.font, "§b=== GYROSPHERE OS v4.2 ===", this.width / 2, top + 10, 0x55FFFF);
        g.drawCenteredString(this.font, "§7Aktualny bieg: " + modeNames[this.gyro.getSpeedMode()]
                + " §7| Światła: " + (this.gyro.areLightsOn() ? "§aWŁ." : "§8WYŁ."), this.width / 2, top + 25, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
