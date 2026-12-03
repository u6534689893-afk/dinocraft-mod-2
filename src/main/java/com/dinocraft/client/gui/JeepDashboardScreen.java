package com.dinocraft.client.gui;

import com.dinocraft.entity.vehicle.JpJeepEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class JeepDashboardScreen extends Screen {
    private final JpJeepEntity jeep;

    public JeepDashboardScreen(JpJeepEntity jeep) {
        super(Component.literal("Komputer Pokładowy Jeepa #18"));
        this.jeep = jeep;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        this.addRenderableWidget(Button.builder(Component.literal("Bieg 1: Patrol"), b -> this.jeep.setGearMode(0))
                .bounds(cx - 115, cy - 45, 110, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Bieg 2: Safari"), b -> this.jeep.setGearMode(1))
                .bounds(cx + 5, cy - 45, 110, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Bieg 3: Pościg"), b -> this.jeep.setGearMode(2))
                .bounds(cx - 115, cy - 20, 110, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Bieg 4: UCIECZKA!"), b -> this.jeep.setGearMode(3))
                .bounds(cx + 5, cy - 20, 110, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Reflektory Drogowe"), b -> this.jeep.toggleHeadlights())
                .bounds(cx - 115, cy + 10, 110, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Klakson Odstraszający"), b -> this.jeep.honkAndScare())
                .bounds(cx + 5, cy + 10, 110, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("DOPALACZ NITRO (ZRYW!)"), b -> {
            this.jeep.activateNitroBoost();
            this.onClose();
        }).bounds(cx - 115, cy + 36, 230, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Zamknij Panel"), b -> this.onClose())
                .bounds(cx - 55, cy + 66, 110, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int left = this.width / 2 - 130;
        int top = this.height / 2 - 90;
        int right = this.width / 2 + 130;
        int bottom = this.height / 2 + 95;

        g.fill(left - 2, top - 2, right + 2, bottom + 2, 0xFFD9381E);
        g.fill(left, top, right, bottom, 0xFF1A1412);

        String[] gears = {"§a1 - PATROL", "§e2 - SAFARI", "§63 - POŚCIG", "§c§l4 - UCIECZKA TURBO"};
        g.drawCenteredString(this.font, "§c=== JURASSIC PARK JEEP #18 ===", this.width / 2, top + 10, 0xFF5533);
        g.drawCenteredString(this.font, "§7Bieg: " + gears[this.jeep.getGearMode()]
                + " §7| Reflektory: " + (this.jeep.areHeadlightsOn() ? "§aWŁ." : "§8WYŁ."), this.width / 2, top + 25, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
