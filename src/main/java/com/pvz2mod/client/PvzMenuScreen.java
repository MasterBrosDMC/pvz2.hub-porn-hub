package com.pvz2mod.client;

import com.pvz2mod.system.CampaignManager;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

public class PvzMenuScreen extends Screen {
    public PvzMenuScreen() {
        super(Component.literal("Plantas vs Zombies 2"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2 - 110;
        int cy = this.height / 2 - 42;

        this.addRenderableWidget(Button.builder(Component.literal("Empezar Mundo 1 - Día 1"), b -> {
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.connection.sendCommand("pvz iniciar");
                this.onClose();
            }
        }).bounds(cx, cy, 220, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Opciones"), b -> {
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options));
            }
        }).bounds(cx, cy + 26, 220, 20).build());

        boolean unlocked = CampaignManager.isInfiniteUnlocked();
        String infLabel = unlocked ? "Supervivencia Infinita" : "Supervivencia Infinita (Bloqueado hasta Piscina)";
        Button infBtn = Button.builder(Component.literal(infLabel), b -> {
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.connection.sendCommand("pvz infinito");
                this.onClose();
            }
        }).bounds(cx, cy + 52, 220, 20).build();
        infBtn.active = unlocked;
        this.addRenderableWidget(infBtn);
    }
}
