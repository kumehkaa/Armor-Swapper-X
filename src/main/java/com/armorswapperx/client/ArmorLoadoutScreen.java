/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.GuiGraphics
 *  net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.world.entity.player.Inventory
 *  net.minecraft.world.inventory.AbstractContainerMenu
 *  net.minecraft.world.inventory.Slot
 */
package com.armorswapperx.client;

import com.armorswapperx.screen.ArmorLoadoutMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class ArmorLoadoutScreen
extends AbstractContainerScreen<ArmorLoadoutMenu> {
    public ArmorLoadoutScreen(ArmorLoadoutMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 210;
        this.imageHeight = 210;
        this.inventoryLabelY = 99;
    }

    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int left = this.leftPos;
        int top = this.topPos;
        graphics.fill(left, top, left + this.imageWidth, top + this.imageHeight, -15394529);
        graphics.fill(left + 1, top + 1, left + this.imageWidth - 1, top + 21, -14538702);
        graphics.fill(left + 8, top + 46, left + this.imageWidth - 8, top + 91, -14670547);
        graphics.fill(left + 8, top + 94, left + this.imageWidth - 8, top + this.imageHeight - 8, -14670547);
        graphics.fill(left + 8, top + 45, left + this.imageWidth - 8, top + 46, -12498601);
        graphics.fill(left + 8, top + 92, left + this.imageWidth - 8, top + 93, -12498601);
        int tabWidth = 44;
        int tabGap = 6;
        int tabStart = (this.imageWidth - (3 * tabWidth + 2 * tabGap)) / 2;
        for (int i = 0; i < 3; ++i) {
            boolean hovered;
            int x = left + tabStart + i * (tabWidth + tabGap);
            boolean selected = i == ((ArmorLoadoutMenu)this.menu).getSelectedLoadout();
            boolean bl = hovered = mouseX >= x && mouseX < x + tabWidth && mouseY >= top + 25 && mouseY < top + 44;
            int color = selected ? -2578097 : (hovered ? -10919053 : -13354170);
            graphics.fill(x - 1, top + 24, x + tabWidth + 1, top + 45, selected ? -1194378 : -15262943);
            graphics.fill(x, top + 25, x + tabWidth, top + 44, color);
            graphics.drawCenteredString(this.font, Integer.toString(i + 1), x + tabWidth / 2, top + 30, selected ? -15065822 : -1578256);
        }
        graphics.drawCenteredString(this.font, (Component)Component.translatable((String)"screen.armorswapperx.helmet"), left + 52, top + 48, -4208943);
        graphics.drawCenteredString(this.font, (Component)Component.translatable((String)"screen.armorswapperx.chestplate"), left + 88, top + 48, -4208943);
        graphics.drawCenteredString(this.font, (Component)Component.translatable((String)"screen.armorswapperx.leggings"), left + 124, top + 48, -4208943);
        graphics.drawCenteredString(this.font, (Component)Component.translatable((String)"screen.armorswapperx.boots"), left + 160, top + 48, -4208943);
        graphics.drawString(this.font, (Component)Component.translatable((String)"screen.armorswapperx.drag_hint"), left + 10, top + 82, -7366490, false);
        for (Slot slot : ((ArmorLoadoutMenu)this.menu).slots) {
            int x = left + slot.x;
            int y = top + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, -15657702);
            graphics.fill(x, y, x + 16, y + 16, slot.hasItem() ? -12959154 : -14012359);
        }
    }

    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 10, 7, -723206, false);
        MutableComponent selectedSet = Component.translatable((String)"screen.armorswapperx.selected_set", (Object[])new Object[]{((ArmorLoadoutMenu)this.menu).getSelectedLoadout() + 1});
        graphics.drawString(this.font, (Component)selectedSet, this.imageWidth - 10 - this.font.width((FormattedText)selectedSet), 9, -1788068, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, -1, false);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int loadout;
            int relativeX = (int)mouseX - this.leftPos;
            int relativeY = (int)mouseY - this.topPos;
            int tabWidth = 44;
            int tabGap = 6;
            int tabStart = (this.imageWidth - (3 * tabWidth + 2 * tabGap)) / 2;
            int offset = relativeX - tabStart;
            if (relativeY >= 25 && relativeY < 44 && offset >= 0 && (loadout = offset / (tabWidth + tabGap)) >= 0 && loadout < 3 && offset % (tabWidth + tabGap) < tabWidth) {
                this.minecraft.gameMode.handleInventoryButtonClick(((ArmorLoadoutMenu)this.menu).containerId, loadout);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

}

