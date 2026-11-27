package com.afe.client.screen;

import com.afe.Afe;
import com.afe.container.CelestialAltarContainer;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;

public class CelestialAltarScreen extends ContainerScreen<CelestialAltarContainer> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Afe.MOD_ID, "textures/gui/celestial_altar.png");

    private static final int TEXTURE_W = 218;
    private static final int TEXTURE_H = 245;

    public CelestialAltarScreen(CelestialAltarContainer menu, PlayerInventory inv, ITextComponent title) {
        super(menu, inv, title);
        this.imageWidth = TEXTURE_W;
        this.imageHeight = TEXTURE_H;
    }

    @Override
    protected void renderBg(MatrixStack ms, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.minecraft.getTextureManager().bind(TEXTURE);
        this.blit(ms, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, TEXTURE_W, TEXTURE_H);
    }

    @Override
    protected void renderLabels(MatrixStack ms, int mouseX, int mouseY) {
        String title = this.title.getString();
        int width = this.font.width(title);
        this.font.drawShadow(ms, title, (this.imageWidth - width) / 2.0F, 8, 0xFFFFFF);
    }
}
