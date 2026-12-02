package com.dinocraft.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class CageMonitorScreen extends Screen {
    private final BlockPos pos;
    @Nullable
    private final CompoundTag data;

    public CageMonitorScreen(BlockPos pos, @Nullable CompoundTag data) {
        super(Component.literal("System Monitoringu Jurassic Park"));
        this.pos = pos;
        this.data = data;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        this.addRenderableWidget(Button.builder(Component.literal("Zamknij Monitor"), btn -> this.onClose())
                .bounds(centerX - 60, centerY + 65, 120, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        int left = this.width / 2 - 125;
        int top = this.height / 2 - 85;
        int right = this.width / 2 + 125;
        int bottom = this.height / 2 + 95;

        // Ramka i tło terminala laboratoryjnego
        graphics.fill(left - 2, top - 2, right + 2, bottom + 2, 0xFF2EA86B);
        graphics.fill(left, top, right, bottom, 0xFF0A1912);

        graphics.drawCenteredString(this.font, "§a=== JURASSIC PARK: MONITORING KLATKI ===", this.width / 2, top + 10, 0x55FF55);

        if (this.data == null || !this.data.contains("DinoID")) {
            graphics.drawCenteredString(this.font, "§cBRAK PRZYPISANEGO DINOZAURA", this.width / 2, top + 55, 0xFF5555);
            graphics.drawCenteredString(this.font, "§7Użyj Strzykawki DNA z próbką na monitorze,", this.width / 2, top + 75, 0xAAAAAA);
            graphics.drawCenteredString(this.font, "§7aby podłączyć monitoring osobnika.", this.width / 2, top + 90, 0xAAAAAA);
        } else {
            String id = this.data.getString("DinoID");
            float hp = this.data.getFloat("Health");
            float maxHp = this.data.getFloat("MaxHealth");
            float hunger = this.data.getFloat("Hunger");
            float age = this.data.getFloat("AgeDays");
            float weight = this.data.getFloat("WeightKg");
            String status = this.data.getString("Status");

            graphics.drawString(this.font, "§7Osobnik: §e" + id, left + 16, top + 34, 0xFFFFFF);
            graphics.drawString(this.font, "§7Status: " + status, left + 16, top + 50, 0xFFFFFF);
            graphics.drawString(this.font, "§7Zdrowie (HP): §c" + hp + " / " + maxHp, left + 16, top + 66, 0xFFFFFF);
            graphics.drawString(this.font, "§7Poziom najedzenia: §6" + hunger + "%", left + 16, top + 82, 0xFFFFFF);
            graphics.drawString(this.font, "§7Wiek: §b" + age + " dni", left + 16, top + 98, 0xFFFFFF);
            graphics.drawString(this.font, "§7Aktualna waga: §a" + weight + " kg", left + 16, top + 114, 0xFFFFFF);

            if (this.data.contains("PosX")) {
                String coords = "X: " + this.data.getInt("PosX") + "  Y: " + this.data.getInt("PosY") + "  Z: " + this.data.getInt("PosZ");
                graphics.drawString(this.font, "§7Lokalizacja GPS: §f" + coords, left + 16, top + 130, 0xFFFFFF);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
