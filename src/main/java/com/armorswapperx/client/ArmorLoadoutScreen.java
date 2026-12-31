package com.armorswapperx.client;

import com.armorswapperx.ArmorSwapperSounds;
import com.armorswapperx.screen.ArmorLoadoutMenu;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.Locale;

public class ArmorLoadoutScreen extends AbstractContainerScreen<ArmorLoadoutMenu> {
    private static final int TAB_WIDTH = 52;
    private static final int TAB_HEIGHT = 18;
    private static final int TAB_GAP = 6;
    private static final int TAB_TOP = 26;

    private long openTimeMs;
    private boolean openedSoundPlayed;
    private int lastHoveredTab = -1;

    public ArmorLoadoutScreen(ArmorLoadoutMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 210;
        this.imageHeight = 200;
        this.inventoryLabelY = 100;
    }

    @Override
    protected void init() {
        super.init();
        if (!this.openedSoundPlayed) {
            this.openTimeMs = Util.getMillis();
            this.openedSoundPlayed = true;
            SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_OPEN.get(), 1.0F, 0.68F);
        }
    }

    @Override
    public void removed() {
        SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_CLOSE.get(), 1.0F, 0.55F);
        super.removed();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        float elapsedSec = Math.max(0.0F, (Util.getMillis() - this.openTimeMs) / 1000.0F);
        float anim = SaoUiRenderer.easeOutCubic(elapsedSec / 0.18F);

        int left = this.leftPos;
        int top = this.topPos;
        int activeLoadout = this.menu.getActiveLoadout();
        int selectedLoadout = this.menu.getSelectedLoadout();
        boolean locked = this.menu.isViewingActiveLoadout();

        // Main SAO Aincrad frosted glass window
        SaoUiRenderer.drawFrostedPanel(graphics, left, top, this.imageWidth, this.imageHeight, anim, locked);
        SaoUiRenderer.drawCornerBrackets(graphics, left - 2, top - 2, this.imageWidth + 4, this.imageHeight + 4,
                7, 2, SaoUiRenderer.withAlpha(locked ? SaoUiRenderer.GOLD_LIGHT : SaoUiRenderer.CYAN_LIGHT, 0.8F * anim));

        // Dark charcoal-slate header strip with gold/cyan accent line
        SaoUiRenderer.drawDarkHeader(graphics, left, top, this.imageWidth, 22, anim, locked ? SaoUiRenderer.GOLD : SaoUiRenderer.CYAN);
        SaoUiRenderer.drawDiamond(graphics, left + 10, top + 10.5F, 2.8F,
                SaoUiRenderer.withAlpha(locked ? SaoUiRenderer.GOLD_LIGHT : SaoUiRenderer.CYAN_LIGHT, anim));

        // 3 Aincrad Set Tabs
        int tabStart = this.tabStartX();
        int hoveredTab = -1;
        for (int i = 0; i < 3; ++i) {
            int tx = left + tabStart + i * (TAB_WIDTH + TAB_GAP);
            int ty = top + TAB_TOP;
            boolean selected = i == selectedLoadout;
            boolean isActiveSet = i == activeLoadout;
            boolean hovered = mouseX >= tx && mouseX < tx + TAB_WIDTH && mouseY >= ty && mouseY < ty + TAB_HEIGHT;
            if (hovered) {
                hoveredTab = i;
            }

            int fillTop = selected ? SaoUiRenderer.GOLD_TOP : (hovered ? 0xE8E6EEF8 : 0xE02D3542);
            int fillBot = selected ? SaoUiRenderer.GOLD_BOT : (hovered ? 0xE8CFDCEB : 0xE0202630);
            int border = selected ? SaoUiRenderer.GOLD_LIGHT : (isActiveSet ? SaoUiRenderer.GOLD : (hovered ? SaoUiRenderer.CYAN : SaoUiRenderer.BORDER_SLATE));
            graphics.fillGradient(tx, ty, tx + TAB_WIDTH, ty + TAB_HEIGHT,
                    SaoUiRenderer.withAlpha(fillTop, anim), SaoUiRenderer.withAlpha(fillBot, anim));
            SaoUiRenderer.drawBorder(graphics, tx, ty, TAB_WIDTH, TAB_HEIGHT, SaoUiRenderer.withAlpha(border, anim));

            if (isActiveSet) {
                SaoUiRenderer.drawDiamond(graphics, tx + 8, ty + TAB_HEIGHT / 2.0F, 2.5F,
                        SaoUiRenderer.withAlpha(selected ? 0xFFFFFFFF : SaoUiRenderer.GOLD_LIGHT, anim));
            }

            String tabText = "SET " + (i + 1);
            int textColor = selected ? SaoUiRenderer.TEXT_DARK : (hovered ? SaoUiRenderer.TEXT_DARK : SaoUiRenderer.TEXT_LIGHT);
            boolean textShadow = !selected && !hovered;
            graphics.drawString(this.font, tabText,
                    tx + (TAB_WIDTH - this.font.width(tabText)) / 2 + (isActiveSet ? 3 : 0),
                    ty + 5, SaoUiRenderer.withAlpha(textColor, anim), textShadow);
        }

        if (hoveredTab != this.lastHoveredTab) {
            if (hoveredTab >= 0) {
                SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_HOVER.get(), 1.0F + hoveredTab * 0.04F, 0.35F);
            }
            this.lastHoveredTab = hoveredTab;
        }

        // Armor loadout section recessed panel
        graphics.fill(left + 10, top + 47, left + this.imageWidth - 10, top + 95,
                SaoUiRenderer.withAlpha(locked ? 0x44EBAA1E : 0x26222A35, anim));
        SaoUiRenderer.drawBorder(graphics, left + 10, top + 47, this.imageWidth - 20, 48,
                SaoUiRenderer.withAlpha(locked ? SaoUiRenderer.GOLD : SaoUiRenderer.DIVIDER, anim));

        // Subtle armor slot column labels
        int labelColor = SaoUiRenderer.withAlpha(locked ? SaoUiRenderer.GOLD_DARK : SaoUiRenderer.TEXT_MUTED, anim);
        Component hLbl = Component.translatable("screen.armorswapperx.helmet");
        Component cLbl = Component.translatable("screen.armorswapperx.chestplate");
        Component lLbl = Component.translatable("screen.armorswapperx.leggings");
        Component bLbl = Component.translatable("screen.armorswapperx.boots");
        graphics.drawString(this.font, hLbl, left + 52 - this.font.width(hLbl) / 2, top + 50, labelColor, false);
        graphics.drawString(this.font, cLbl, left + 88 - this.font.width(cLbl) / 2, top + 50, labelColor, false);
        graphics.drawString(this.font, lLbl, left + 124 - this.font.width(lLbl) / 2, top + 50, labelColor, false);
        graphics.drawString(this.font, bLbl, left + 160 - this.font.width(bLbl) / 2, top + 50, labelColor, false);

        Component hint = locked
                ? Component.translatable("screen.armorswapperx.locked_active_hint")
                : Component.translatable("screen.armorswapperx.drag_hint");
        String hintStr = this.font.plainSubstrByWidth(hint.getString(), this.imageWidth - 28);
        graphics.drawString(this.font, hintStr, left + (this.imageWidth - this.font.width(hintStr)) / 2, top + 83,
                SaoUiRenderer.withAlpha(locked ? SaoUiRenderer.GOLD_DARK : SaoUiRenderer.TEXT_MUTED, anim), false);

        // Inventory divider accent
        graphics.fill(left + 10, top + 98, left + this.imageWidth - 10, top + 99, SaoUiRenderer.withAlpha(SaoUiRenderer.DIVIDER, anim));

        // Draw crisp recessed SAO slots (first 4 are armor loadout slots)
        for (int idx = 0; idx < this.menu.slots.size(); ++idx) {
            Slot slot = this.menu.slots.get(idx);
            int sx = left + slot.x;
            int sy = top + slot.y;
            boolean slotLocked = locked && idx < 4;
            SaoUiRenderer.drawSlotFrame(graphics, sx, sy, 16, slot.hasItem(), slotLocked);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        String titleUpper = this.title.getString().toUpperCase(Locale.ROOT);
        graphics.drawString(this.font, titleUpper, 17, 7, SaoUiRenderer.TEXT_LIGHT, false);

        Component selectedSet = Component.translatable("screen.armorswapperx.selected_set", this.menu.getSelectedLoadout() + 1);
        int badgeW = this.font.width(selectedSet) + 10;
        int bx = this.imageWidth - badgeW - 6;
        boolean locked = this.menu.isViewingActiveLoadout();
        graphics.fill(bx, 5, bx + badgeW, 17, locked ? SaoUiRenderer.GOLD : SaoUiRenderer.CYAN);
        graphics.drawString(this.font, selectedSet, bx + (badgeW - this.font.width(selectedSet)) / 2, 7, SaoUiRenderer.TEXT_DARK, false);

        graphics.drawString(this.font, this.playerInventoryTitle, 26, this.inventoryLabelY, SaoUiRenderer.TEXT_MUTED, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int relativeX = (int) mouseX - this.leftPos;
            int relativeY = (int) mouseY - this.topPos;
            int tabStart = this.tabStartX();
            int offset = relativeX - tabStart;
            if (relativeY >= TAB_TOP && relativeY < TAB_TOP + TAB_HEIGHT && offset >= 0) {
                int loadout = offset / (TAB_WIDTH + TAB_GAP);
                if (loadout >= 0 && loadout < 3 && offset % (TAB_WIDTH + TAB_GAP) < TAB_WIDTH) {
                    if (loadout != this.menu.getSelectedLoadout()) {
                        SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_TAB.get(), 0.96F + loadout * 0.05F, 0.65F);
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, loadout);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int tabStartX() {
        return (this.imageWidth - (3 * TAB_WIDTH + 2 * TAB_GAP)) / 2;
    }
}
