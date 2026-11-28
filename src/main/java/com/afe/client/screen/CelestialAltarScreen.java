package com.afe.client.screen;

import com.afe.Afe;
import com.afe.container.CelestialAltarContainer;
import com.afe.container.CelestialAltarSlot;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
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

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        // Suppress the normal 16px draw for the single slot so it is not drawn twice.
        Slot s0 = this.menu.slots.get(0);
        if (s0 instanceof CelestialAltarSlot) {
            ((CelestialAltarSlot) s0).suppressRender = true;
        }
        super.render(ms, mouseX, mouseY, partialTicks);
        if (s0 instanceof CelestialAltarSlot) {
            ((CelestialAltarSlot) s0).suppressRender = false;
        }

        // Draw the enlarged, centred icon for the single slot.
        if (s0 instanceof CelestialAltarSlot && !s0.getItem().isEmpty()) {
            CelestialAltarSlot s = (CelestialAltarSlot) s0;
            renderScaledItem(ms, s0.getItem(), s.getCellCenterX(), s.getCellCenterY(), s.getItemScale());
        }

        // The standard tooltip pass saw an empty stack for that slot, so draw its tooltip here.
        if (this.hoveredSlot instanceof CelestialAltarSlot && this.hoveredSlot.hasItem()) {
            this.renderTooltip(ms, this.hoveredSlot.getItem(), mouseX, mouseY);
        }
        // Player inventory tooltips (ContainerScreen's own render pass does not draw them here).
        if (this.hoveredSlot != null && !(this.hoveredSlot instanceof CelestialAltarSlot)
                && this.hoveredSlot.hasItem()) {
            this.renderTooltip(ms, this.hoveredSlot.getItem(), mouseX, mouseY);
        }
    }

    private void renderScaledItem(MatrixStack ms, ItemStack stack, int centerX, int centerY, float scale) {
        RenderSystem.pushMatrix();
        RenderSystem.translatef(this.leftPos + centerX, this.topPos + centerY, 100.0F);
        RenderSystem.scalef(scale, scale, 1.0F);
        this.itemRenderer.renderGuiItem(stack, -8, -8);
        this.itemRenderer.renderGuiItemDecorations(this.font, stack, -8, -8);
        RenderSystem.popMatrix();
    }
}
