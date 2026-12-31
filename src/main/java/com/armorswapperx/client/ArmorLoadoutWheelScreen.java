package com.armorswapperx.client;

import com.armorswapperx.ArmorSwapperSounds;
import com.armorswapperx.network.ArmorLoadoutNetwork;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class ArmorLoadoutWheelScreen extends Screen {
    private static final int OPTION_COUNT = 3;
    private static final int OPTION_WIDTH = 112;
    private static final int OPTION_HEIGHT = 40;
    private static final int DETAIL_ROW_HEIGHT = 56;
    private static final int DETAIL_ROW_GAP = 10;
    private static final int DETAIL_PANEL_GAP = 12;
    private static final int LAYOUT_BUTTON_WIDTH = 96;
    private static final int LAYOUT_BUTTON_HEIGHT = 20;
    private static final int RENAME_BUTTON_WIDTH = 78;
    private static final int RENAME_BUTTON_GAP = 6;
    private static final int RENAME_DIALOG_HEIGHT = 126;
    private static final int RENAME_DIALOG_CLOSED = 0;
    private static final int RENAME_DIALOG_SELECT = 1;
    private static final int RENAME_DIALOG_EDIT = 2;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private static boolean detailedLayout;

    private final boolean hasLoadoutItem;
    private final int toolSlot;
    private final int activeLoadout;
    private final ItemStack[][] loadouts;
    private final String[] loadoutNames;

    private int statsScroll;
    private int maxStatsScroll;
    private int renameDialogMode = RENAME_DIALOG_CLOSED;
    private int renamingLoadout = -1;
    private EditBox renameField;

    private long openTimeMs;
    private boolean openedSoundPlayed;
    private boolean closingForSwap;
    private int lastHoveredLoadout = -1;
    private String lastHoverKey = "";

    public ArmorLoadoutWheelScreen(boolean hasLoadoutItem, int toolSlot, int activeLoadout, ItemStack[][] loadouts, String[] loadoutNames) {
        super(Component.translatable("screen.armorswapperx.wheel_title"));
        this.hasLoadoutItem = hasLoadoutItem;
        this.toolSlot = toolSlot;
        this.activeLoadout = activeLoadout;
        this.loadouts = loadouts;
        this.loadoutNames = loadoutNames;
    }

    @Override
    protected void init() {
        super.init();
        if (!this.openedSoundPlayed) {
            this.openTimeMs = Util.getMillis();
            this.openedSoundPlayed = true;
            SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_OPEN.get(), 1.0F, 0.72F);
        }

        int dialogWidth = Math.min(288, this.width - 24);
        int dialogLeft = (this.width - dialogWidth) / 2;
        int dialogTop = (this.height - RENAME_DIALOG_HEIGHT) / 2;
        this.renameField = new EditBox(
                this.font,
                dialogLeft + 14,
                dialogTop + 46,
                dialogWidth - 28,
                20,
                Component.translatable("screen.armorswapperx.loadout_name")
        );
        this.renameField.setMaxLength(32);
        this.renameField.setVisible(this.renameDialogMode == RENAME_DIALOG_EDIT);
        this.renameField.active = this.renameDialogMode == RENAME_DIALOG_EDIT;
        this.renameField.setTextColor(SaoUiRenderer.TEXT_LIGHT);
        this.renameField.setBordered(true);
        this.addRenderableWidget(this.renameField);
    }

    @Override
    public void removed() {
        if (!this.closingForSwap) {
            SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_CLOSE.get(), 1.0F, 0.58F);
        }
        super.removed();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float elapsedSec = Math.max(0.0F, (Util.getMillis() - this.openTimeMs) / 1000.0F);
        float anim = SaoUiRenderer.easeOutCubic(elapsedSec / 0.22F);
        float yOffset = (1.0F - anim) * 10.0F;

        // Subtle NerveGear / Aincrad translucent blue-slate backdrop
        graphics.fillGradient(0, 0, this.width, this.height,
                SaoUiRenderer.withAlpha(0x780C1522, anim),
                SaoUiRenderer.withAlpha(0x9A060B12, anim));

        int hoveredLoadout = this.renameDialogMode == RENAME_DIALOG_CLOSED ? this.getHoveredLoadout(mouseX, mouseY) : -1;
        this.updateHoverSounds(mouseX, mouseY, hoveredLoadout);

        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, yOffset, 0.0F);
        if (detailedLayout) {
            this.renderDetailedLayout(graphics, mouseX, mouseY, hoveredLoadout, anim, elapsedSec);
        } else {
            this.renderSimpleLayout(graphics, mouseX, mouseY, hoveredLoadout, anim, elapsedSec);
        }
        graphics.pose().popPose();

        this.renderBottomBar(graphics, mouseX, mouseY, anim);

        if (this.renameDialogMode != RENAME_DIALOG_CLOSED) {
            graphics.pose().pushPose();
            try {
                graphics.pose().translate(0.0D, 0.0D, 500.0D);
                this.renderRenameDialog(graphics, mouseX, mouseY);
                super.render(graphics, mouseX, mouseY, partialTick);
            } finally {
                graphics.pose().popPose();
            }
            return;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void updateHoverSounds(int mouseX, int mouseY, int hoveredLoadout) {
        if (this.renameDialogMode == RENAME_DIALOG_CLOSED) {
            if (hoveredLoadout != this.lastHoveredLoadout) {
                if (hoveredLoadout >= 0) {
                    SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_HOVER.get(), 1.0F + hoveredLoadout * 0.04F, 0.42F);
                }
                this.lastHoveredLoadout = hoveredLoadout;
            }
            String key = "";
            if (this.isRenameButton(mouseX, mouseY) && this.hasLoadoutItem) {
                key = "rename_btn";
            } else if (this.isLayoutButton(mouseX, mouseY)) {
                key = "layout_btn";
            }
            if (!key.equals(this.lastHoverKey)) {
                if (!key.isEmpty()) {
                    SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_HOVER.get(), 1.08F, 0.36F);
                }
                this.lastHoverKey = key;
            }
        } else {
            this.lastHoveredLoadout = -1;
            String key = "";
            if (this.renameDialogMode == RENAME_DIALOG_SELECT) {
                int sel = this.getRenameSelection(mouseX, mouseY);
                if (sel >= 0) {
                    key = "rsel_" + sel;
                } else if (this.isRenameSelectionCancel(mouseX, mouseY)) {
                    key = "rcancel";
                }
            } else if (this.renameDialogMode == RENAME_DIALOG_EDIT) {
                if (this.isRenameDialogButton(mouseX, mouseY, true)) {
                    key = "rsave";
                } else if (this.isRenameDialogButton(mouseX, mouseY, false)) {
                    key = "redit_cancel";
                }
            }
            if (!key.equals(this.lastHoverKey)) {
                if (!key.isEmpty()) {
                    SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_HOVER.get(), 1.05F, 0.36F);
                }
                this.lastHoverKey = key;
            }
        }
    }

    private void renderHeaderBanner(GuiGraphics graphics, int centerX, int y, float alpha) {
        String titleStr = this.title.getString().toUpperCase(Locale.ROOT);
        int textW = this.font.width(titleStr);
        int barW = Math.min(this.width - 40, Math.max(180, textW + 52));
        int left = centerX - barW / 2;

        // Horizontal decorative wings extending left/right
        int wingLen = Math.min(48, Math.max(12, left - 20));
        if (wingLen > 8) {
            graphics.fill(left - wingLen - 6, y + 9, left - 6, y + 10, SaoUiRenderer.withAlpha(SaoUiRenderer.CYAN_SOFT, alpha));
            graphics.fill(left + barW + 6, y + 9, left + barW + 6 + wingLen, y + 10, SaoUiRenderer.withAlpha(SaoUiRenderer.CYAN_SOFT, alpha));
            SaoUiRenderer.drawDiamond(graphics, left - wingLen - 9, y + 9.5F, 2.5F, SaoUiRenderer.withAlpha(SaoUiRenderer.GOLD, alpha));
            SaoUiRenderer.drawDiamond(graphics, left + barW + wingLen + 9, y + 9.5F, 2.5F, SaoUiRenderer.withAlpha(SaoUiRenderer.GOLD, alpha));
        }

        SaoUiRenderer.drawDarkHeader(graphics, left, y, barW, 20, alpha, SaoUiRenderer.GOLD);
        SaoUiRenderer.drawDiamond(graphics, left + 12, y + 9.5F, 3.0F, SaoUiRenderer.withAlpha(SaoUiRenderer.GOLD_LIGHT, alpha));
        SaoUiRenderer.drawDiamond(graphics, left + barW - 12, y + 9.5F, 3.0F, SaoUiRenderer.withAlpha(SaoUiRenderer.GOLD_LIGHT, alpha));
        graphics.drawCenteredString(this.font, titleStr, centerX, y + 6, SaoUiRenderer.withAlpha(SaoUiRenderer.TEXT_LIGHT, alpha));
    }

    private void renderSimpleLayout(GuiGraphics graphics, int mouseX, int mouseY, int hoveredLoadout, float anim, float timeSec) {
        int centerX = this.width / 2;
        int centerY = this.height / 2 + 4;
        Minecraft minecraft = Minecraft.getInstance();

        // Top Aincrad header banner
        int headerY = Math.max(8, centerY - 134);
        this.renderHeaderBanner(graphics, centerX, headerY, anim);

        boolean goldHalo = hoveredLoadout >= 0 && this.getSwapWarning(hoveredLoadout) == null;
        float haloRadius = 56.0F * (0.88F + 0.12F * anim);

        // Connector lines drawn behind cards and central ring
        for (int i = 0; i < OPTION_COUNT; ++i) {
            int cx = this.optionX(i) + OPTION_WIDTH / 2;
            int cy = this.optionY(i) + OPTION_HEIGHT / 2;
            boolean active = i == this.activeLoadout;
            boolean hovered = i == hoveredLoadout;
            boolean blocked = this.getSwapWarning(i) != null;

            double dx = cx - centerX;
            double dy = cy - centerY;
            double len = Math.max(1.0, Math.hypot(dx, dy));
            float sx = centerX + (float) (dx / len * (haloRadius + 1.0F));
            float sy = centerY + (float) (dy / len * (haloRadius + 1.0F));
            int lineColor = hovered
                    ? (blocked ? SaoUiRenderer.HP_RED : SaoUiRenderer.GOLD_LIGHT)
                    : (active ? SaoUiRenderer.GOLD : SaoUiRenderer.CYAN_SOFT);
            SaoUiRenderer.drawThickLine(graphics, sx, sy, cx, cy, hovered ? 2.0F : 1.2F, SaoUiRenderer.withAlpha(lineColor, anim));
        }

        // Rotating Aincrad orbital ring behind the player preview
        SaoUiRenderer.drawOrbitalHalo(graphics, centerX, centerY, haloRadius, timeSec, anim, goldHalo);

        // Central translucent character pedestal
        if (minecraft.player != null) {
            int previewWidth = 76;
            int previewHeight = 104;
            int previewTop = centerY - previewHeight / 2;
            SaoUiRenderer.drawCornerBrackets(graphics, centerX - previewWidth / 2 - 4, previewTop - 2,
                    previewWidth + 8, previewHeight + 4, 8, 2,
                    SaoUiRenderer.withAlpha(goldHalo ? SaoUiRenderer.GOLD_LIGHT : SaoUiRenderer.CYAN_LIGHT, 0.85F * anim));

            this.renderPlayerPreview(
                    graphics,
                    minecraft,
                    centerX,
                    previewTop + previewHeight - 4,
                    this.getPreviewScale(previewWidth, previewHeight),
                    mouseX,
                    mouseY,
                    hoveredLoadout
            );

            // Small preview / equipped badge right under the avatar
            if (hoveredLoadout >= 0 || this.activeLoadout >= 0) {
                boolean previewing = hoveredLoadout >= 0 && hoveredLoadout != this.activeLoadout;
                Component badge = Component.translatable(previewing ? "screen.armorswapperx.preview_badge" : "screen.armorswapperx.equipped_badge");
                int badgeW = this.font.width(badge) + 12;
                int bx = centerX - badgeW / 2;
                int by = previewTop + previewHeight + 4;
                graphics.fill(bx, by, bx + badgeW, by + 12,
                        SaoUiRenderer.withAlpha(previewing ? SaoUiRenderer.GOLD : 0xD8222831, anim));
                SaoUiRenderer.drawBorder(graphics, bx, by, badgeW, 12,
                        SaoUiRenderer.withAlpha(previewing ? SaoUiRenderer.GOLD_LIGHT : SaoUiRenderer.CYAN, anim));
                graphics.drawString(this.font, badge, centerX - this.font.width(badge) / 2, by + 2,
                        SaoUiRenderer.withAlpha(previewing ? SaoUiRenderer.TEXT_DARK : SaoUiRenderer.CYAN_LIGHT, anim), !previewing);
            }
        }

        // Status pill below wheel
        Component blockedWarning = this.getSwapWarning(hoveredLoadout);
        Component status = blockedWarning;
        if (status == null && hoveredLoadout >= 0) {
            status = this.getLowDurabilityWarning(hoveredLoadout);
        }
        if (status == null) {
            if (!this.hasLoadoutItem) {
                status = Component.translatable("message.armorswapperx.item_required");
            } else {
                status = hoveredLoadout >= 0
                        ? this.getLoadoutLabel(hoveredLoadout, hoveredLoadout == this.activeLoadout)
                        : Component.translatable("screen.armorswapperx.wheel_hint");
            }
        }
        int statusTextColor = blockedWarning != null || !this.hasLoadoutItem
                ? 0xFFFF8A80
                : this.getLowDurabilityWarning(hoveredLoadout) != null ? SaoUiRenderer.GOLD_LIGHT : SaoUiRenderer.TEXT_LIGHT;
        int statusAccent = blockedWarning != null || !this.hasLoadoutItem
                ? SaoUiRenderer.HP_RED
                : this.getLowDurabilityWarning(hoveredLoadout) != null ? SaoUiRenderer.GOLD : SaoUiRenderer.CYAN;
        int statusW = Math.min(this.width - 28, this.font.width(status) + 22);
        int statusY = Math.min(this.height - 54, centerY + 94);
        graphics.fill(centerX - statusW / 2, statusY, centerX + statusW / 2, statusY + 16, SaoUiRenderer.withAlpha(0xCC1E2632, anim));
        SaoUiRenderer.drawBorder(graphics, centerX - statusW / 2, statusY, statusW, 16, SaoUiRenderer.withAlpha(statusAccent, anim));
        graphics.drawCenteredString(this.font, status, centerX, statusY + 4, SaoUiRenderer.withAlpha(statusTextColor, anim));

        // 3 Aincrad Loadout Medallion Cards
        ItemStack tooltipStack = ItemStack.EMPTY;
        for (int i = 0; i < OPTION_COUNT; ++i) {
            int x = this.optionX(i);
            int y = this.optionY(i);
            boolean hovered = i == hoveredLoadout;
            boolean active = i == this.activeLoadout;
            boolean blocked = this.getSwapWarning(i) != null;

            SaoUiRenderer.drawLoadoutCard(graphics, x, y, OPTION_WIDTH, OPTION_HEIGHT, anim, hovered, active, blocked);

            // Circular medallion icon on left
            float medCx = x + 20.0F;
            float medCy = y + OPTION_HEIGHT / 2.0F;
            SaoUiRenderer.drawMedallion(graphics, medCx, medCy, 13.5F, anim, hovered && !blocked, active);

            ItemStack icon = this.getLoadoutIcon(i);
            if (icon.isEmpty()) {
                graphics.drawCenteredString(this.font, Integer.toString(i + 1), x + 20, y + 16,
                        SaoUiRenderer.withAlpha(active ? SaoUiRenderer.GOLD_LIGHT : SaoUiRenderer.TEXT_LIGHT_MUTED, anim));
            } else {
                graphics.renderItem(icon, x + 12, y + 12);
                if (hovered) {
                    tooltipStack = icon;
                }
            }

            // Label + keybind badge + mini durability bar
            int textX = x + 38;
            int maxTextW = OPTION_WIDTH - 44;
            Component label = this.getLoadoutShortLabel(i);
            String visibleLabel = this.font.plainSubstrByWidth(label.getString(), Math.max(10, maxTextW - 14));
            int titleColor = hovered
                    ? (blocked ? 0xFFFFFFFF : SaoUiRenderer.TEXT_DARK)
                    : SaoUiRenderer.TEXT_DARK;
            graphics.drawString(this.font, visibleLabel, textX, y + 7, SaoUiRenderer.withAlpha(titleColor, anim), false);

            // Key hint [1]/[2]/[3] top right
            String keyStr = "[" + (i + 1) + "]";
            int keyColor = hovered ? (blocked ? 0xFFFFD0D0 : 0xFF5D3A00) : SaoUiRenderer.TEXT_MUTED;
            graphics.drawString(this.font, keyStr, x + OPTION_WIDTH - this.font.width(keyStr) - 5, y + 7,
                    SaoUiRenderer.withAlpha(keyColor, anim), false);

            // Sub-status: Active diamond / Empty / Defense summary
            int armorPts = this.getTotalDefense(i);
            if (active) {
                SaoUiRenderer.drawDiamond(graphics, textX + 3, y + 22, 2.8F,
                        SaoUiRenderer.withAlpha(hovered ? 0xFFFFFFFF : SaoUiRenderer.GOLD_DARK, anim));
                graphics.drawString(this.font, Component.translatable("screen.armorswapperx.equipped_badge"),
                        textX + 9, y + 18, SaoUiRenderer.withAlpha(hovered ? 0xFFFFFFFF : SaoUiRenderer.GOLD_DARK, anim), false);
            } else if (this.isLoadoutEmpty(i)) {
                graphics.drawString(this.font, Component.translatable("screen.armorswapperx.empty_slot_short"),
                        textX, y + 18, SaoUiRenderer.withAlpha(hovered ? 0xFFFFD8D8 : SaoUiRenderer.TEXT_MUTED, anim), false);
            } else {
                String defText = "DEF " + armorPts;
                graphics.drawString(this.font, defText, textX, y + 18,
                        SaoUiRenderer.withAlpha(hovered ? 0xFF3E2600 : SaoUiRenderer.TEXT_MUTED, anim), false);
            }

            // Lowest durability mini HP bar along bottom of text column
            int[] minDur = this.getLowestDurability(i);
            if (minDur != null) {
                SaoUiRenderer.drawDurabilityBar(graphics, textX, y + 30, Math.max(20, maxTextW - 2), 3, minDur[0], minDur[1]);
            }
        }

        if (!tooltipStack.isEmpty()) {
            graphics.renderTooltip(this.font, tooltipStack, mouseX, mouseY);
        }
    }

    private void renderDetailedLayout(GuiGraphics graphics, int mouseX, int mouseY, int hoveredLoadout, float anim, float timeSec) {
        int panelLeft = this.detailPanelLeft();
        int panelTop = this.detailPanelTop();
        int panelHeight = this.detailPanelHeight();
        int loadoutWidth = this.detailLoadoutWidth();
        int previewX = panelLeft + loadoutWidth + DETAIL_PANEL_GAP;
        int previewWidth = this.detailPreviewWidth();
        int statsX = previewX + previewWidth + DETAIL_PANEL_GAP;
        int statsWidth = panelLeft + this.detailPanelWidth() - statsX;

        // Aincrad header banner above 3-column window
        this.renderHeaderBanner(graphics, this.width / 2, Math.max(8, panelTop - 28), anim);

        // Left Column: 3 Aincrad Loadout List Cards
        ItemStack tooltipStack = ItemStack.EMPTY;
        for (int i = 0; i < OPTION_COUNT; ++i) {
            int x = panelLeft;
            int y = panelTop + i * (DETAIL_ROW_HEIGHT + DETAIL_ROW_GAP);
            boolean hovered = i == hoveredLoadout;
            boolean active = i == this.activeLoadout;
            boolean blocked = this.getSwapWarning(i) != null;

            SaoUiRenderer.drawLoadoutCard(graphics, x, y, loadoutWidth, DETAIL_ROW_HEIGHT, anim, hovered, active, blocked);

            // Left circular set medallion
            float medCx = x + 20.0F;
            float medCy = y + DETAIL_ROW_HEIGHT / 2.0F;
            SaoUiRenderer.drawMedallion(graphics, medCx, medCy, 12.0F, anim, hovered && !blocked, active);
            graphics.drawCenteredString(this.font, Integer.toString(i + 1), x + 20, y + DETAIL_ROW_HEIGHT / 2 - 4,
                    SaoUiRenderer.withAlpha(active ? SaoUiRenderer.GOLD_LIGHT : SaoUiRenderer.TEXT_LIGHT, anim));

            // Title & key hint
            Component label = this.getLoadoutShortLabel(i);
            String visibleLabel = this.font.plainSubstrByWidth(label.getString(), Math.max(10, loadoutWidth - 78));
            int titleColor = hovered ? (blocked ? 0xFFFFFFFF : SaoUiRenderer.TEXT_DARK) : SaoUiRenderer.TEXT_DARK;
            graphics.drawString(this.font, visibleLabel, x + 38, y + 7, SaoUiRenderer.withAlpha(titleColor, anim), false);

            String keyTag = "[" + (i + 1) + "]";
            graphics.drawString(this.font, keyTag, x + loadoutWidth - this.font.width(keyTag) - 8, y + 7,
                    SaoUiRenderer.withAlpha(hovered ? (blocked ? 0xFFFFD8D8 : 0xFF5D3A00) : SaoUiRenderer.TEXT_MUTED, anim), false);

            // Active pill badge or defense count
            if (active) {
                SaoUiRenderer.drawDiamond(graphics, x + 41, y + 23, 2.6F,
                        SaoUiRenderer.withAlpha(hovered ? 0xFFFFFFFF : SaoUiRenderer.GOLD_DARK, anim));
                graphics.drawString(this.font, Component.translatable("screen.armorswapperx.equipped_badge"),
                        x + 47, y + 19, SaoUiRenderer.withAlpha(hovered ? 0xFFFFFFFF : SaoUiRenderer.GOLD_DARK, anim), false);
            } else if (this.isLoadoutEmpty(i)) {
                graphics.drawString(this.font, Component.translatable("screen.armorswapperx.empty"),
                        x + 38, y + 19, SaoUiRenderer.withAlpha(hovered ? 0xFFFFD8D8 : SaoUiRenderer.TEXT_MUTED, anim), false);
            } else {
                graphics.drawString(this.font, "DEF " + this.getTotalDefense(i),
                        x + 38, y + 19, SaoUiRenderer.withAlpha(hovered ? 0xFF3E2600 : SaoUiRenderer.TEXT_MUTED, anim), false);
            }

            // 4 Armor slot thumbnails + HP-style durability mini bars
            int iconSize = 18;
            int iconGap = 3;
            int iconsWidth = ARMOR_SLOTS.length * iconSize + (ARMOR_SLOTS.length - 1) * iconGap;
            int iconX = x + loadoutWidth - iconsWidth - 8;
            int iconY = y + DETAIL_ROW_HEIGHT - iconSize - 7;
            for (int slot = 0; slot < ARMOR_SLOTS.length; ++slot) {
                int itemX = iconX + slot * (iconSize + iconGap);
                ItemStack armor = this.loadouts[i][slot];
                SaoUiRenderer.drawSlotFrame(graphics, itemX, iconY, iconSize, !armor.isEmpty(), false);
                if (!armor.isEmpty()) {
                    graphics.renderItem(armor, itemX + 1, iconY + 1);
                    if (armor.isDamageableItem()) {
                        int rem = armor.getMaxDamage() - armor.getDamageValue();
                        SaoUiRenderer.drawDurabilityBar(graphics, itemX, iconY + iconSize + 1, iconSize, 2, rem, armor.getMaxDamage());
                    }
                    if (mouseX >= itemX && mouseX < itemX + iconSize && mouseY >= iconY && mouseY < iconY + iconSize) {
                        tooltipStack = armor;
                    }
                }
            }
        }

        // Center Column: Aincrad Holographic Character Stage
        boolean goldGlow = hoveredLoadout >= 0 && this.getSwapWarning(hoveredLoadout) == null;
        SaoUiRenderer.drawDarkStage(graphics, previewX, panelTop, previewWidth, panelHeight, anim, goldGlow);
        float haloCx = previewX + previewWidth / 2.0F;
        float haloCy = panelTop + panelHeight / 2.0F - 4.0F;
        float haloRadius = Math.max(26.0F, Math.min(previewWidth, panelHeight) * 0.36F);
        SaoUiRenderer.drawOrbitalHalo(graphics, haloCx, haloCy, haloRadius, timeSec, anim, goldGlow);

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            this.renderPlayerPreview(
                    graphics,
                    minecraft,
                    previewX + previewWidth / 2,
                    panelTop + panelHeight - 20,
                    this.getPreviewScale(previewWidth, panelHeight - 16),
                    mouseX,
                    mouseY,
                    hoveredLoadout
            );
        }

        // Bottom stage tag
        int displayLoadout = hoveredLoadout >= 0 ? hoveredLoadout : this.activeLoadout;
        if (displayLoadout >= 0) {
            boolean previewing = hoveredLoadout >= 0 && hoveredLoadout != this.activeLoadout;
            String tag = (previewing
                    ? Component.translatable("screen.armorswapperx.preview_badge").getString()
                    : Component.translatable("screen.armorswapperx.equipped_badge").getString())
                    + " · " + this.font.plainSubstrByWidth(this.getLoadoutShortLabel(displayLoadout).getString(), Math.max(20, previewWidth - 72));
            int tagW = Math.min(previewWidth - 10, this.font.width(tag) + 12);
            int tagX = previewX + (previewWidth - tagW) / 2;
            int tagY = panelTop + panelHeight - 16;
            graphics.fill(tagX, tagY, tagX + tagW, tagY + 12,
                    SaoUiRenderer.withAlpha(previewing ? SaoUiRenderer.GOLD : 0xD8202833, anim));
            SaoUiRenderer.drawBorder(graphics, tagX, tagY, tagW, 12,
                    SaoUiRenderer.withAlpha(previewing ? SaoUiRenderer.GOLD_LIGHT : SaoUiRenderer.CYAN, anim));
            graphics.drawString(this.font, tag, previewX + previewWidth / 2 - this.font.width(tag) / 2, tagY + 2,
                    SaoUiRenderer.withAlpha(previewing ? SaoUiRenderer.TEXT_DARK : SaoUiRenderer.CYAN_LIGHT, anim), !previewing);
        }

        // Right Column: Aincrad Frosted Glass Stats Window
        SaoUiRenderer.drawFrostedPanel(graphics, statsX, panelTop, statsWidth, panelHeight, anim, goldGlow);
        SaoUiRenderer.drawDarkHeader(graphics, statsX, panelTop, statsWidth, 22, anim, goldGlow ? SaoUiRenderer.GOLD : SaoUiRenderer.CYAN);
        SaoUiRenderer.drawDiamond(graphics, statsX + 11, panelTop + 10.5F, 2.8F,
                SaoUiRenderer.withAlpha(goldGlow ? SaoUiRenderer.GOLD_LIGHT : SaoUiRenderer.CYAN_LIGHT, anim));
        graphics.drawString(
                this.font,
                Component.translatable("screen.armorswapperx.stats_title"),
                statsX + 18,
                panelTop + 7,
                SaoUiRenderer.withAlpha(SaoUiRenderer.TEXT_LIGHT, anim),
                false
        );

        Component blockedWarning = hoveredLoadout >= 0
                ? this.getSwapWarning(hoveredLoadout)
                : this.hasLoadoutItem ? null : Component.translatable("message.armorswapperx.item_required");
        Component warning = blockedWarning;
        if (warning == null) {
            warning = this.getLowDurabilityWarning(displayLoadout);
        }

        int contentTop = panelTop + 28;
        int innerW = Math.max(1, statsWidth - 18);

        if (warning != null) {
            int warnBg = blockedWarning != null ? 0xCC9E2222 : 0xCC9B6B08;
            int warnBorder = blockedWarning != null ? SaoUiRenderer.HP_RED : SaoUiRenderer.GOLD_LIGHT;
            List<FormattedCharSequence> warnLines = this.font.split(warning, Math.max(1, innerW - 8));
            int warnH = warnLines.size() * 10 + 6;
            graphics.fill(statsX + 8, contentTop - 2, statsX + statsWidth - 8, contentTop - 2 + warnH, SaoUiRenderer.withAlpha(warnBg, anim));
            SaoUiRenderer.drawBorder(graphics, statsX + 8, contentTop - 2, innerW + 2, warnH, SaoUiRenderer.withAlpha(warnBorder, anim));
            for (int w = 0; w < warnLines.size(); ++w) {
                graphics.drawString(this.font, warnLines.get(w), statsX + 12, contentTop + 1 + w * 10, SaoUiRenderer.withAlpha(0xFFFFFFFF, anim), false);
            }
            contentTop += warnH + 4;
        }

        // Graphical SAO Stat Bars (Armor & Toughness) when a loadout is selected
        if (displayLoadout >= 0) {
            int newDef = this.getTotalDefense(displayLoadout);
            float newTough = this.getTotalToughness(displayLoadout);
            int curDef = this.getCurrentEquippedDefense();
            float curTough = this.getCurrentEquippedToughness();

            float defScale = Math.max(20.0F, Math.max(newDef, curDef));
            float toughScale = Math.max(12.0F, Math.max(newTough, curTough));

            int defDelta = newDef - curDef;
            String defVal = newDef + (defDelta != 0 ? String.format(Locale.ROOT, " (%+d)", defDelta) : "");
            graphics.drawString(this.font, Component.translatable("screen.armorswapperx.stats_armor_label"),
                    statsX + 9, contentTop, SaoUiRenderer.withAlpha(SaoUiRenderer.TEXT_DARK, anim), false);
            graphics.drawString(this.font, defVal, statsX + statsWidth - 9 - this.font.width(defVal), contentTop,
                    SaoUiRenderer.withAlpha(defDelta > 0 ? 0xFF288B0B : (defDelta < 0 ? 0xFFC62828 : SaoUiRenderer.TEXT_DARK), anim), false);
            SaoUiRenderer.drawStatBar(graphics, statsX + 9, contentTop + 10, innerW, 5, curDef / defScale, newDef / defScale, SaoUiRenderer.CYAN);
            contentTop += 19;

            float toughDelta = newTough - curTough;
            String toughVal = String.format(Locale.ROOT, "%.1f", newTough)
                    + (Math.abs(toughDelta) >= 0.05F ? String.format(Locale.ROOT, " (%+.1f)", toughDelta) : "");
            graphics.drawString(this.font, Component.translatable("screen.armorswapperx.stats_toughness_label"),
                    statsX + 9, contentTop, SaoUiRenderer.withAlpha(SaoUiRenderer.TEXT_DARK, anim), false);
            graphics.drawString(this.font, toughVal, statsX + statsWidth - 9 - this.font.width(toughVal), contentTop,
                    SaoUiRenderer.withAlpha(toughDelta > 0.05F ? 0xFF288B0B : (toughDelta < -0.05F ? 0xFFC62828 : SaoUiRenderer.TEXT_DARK), anim), false);
            SaoUiRenderer.drawStatBar(graphics, statsX + 9, contentTop + 10, innerW, 5, curTough / toughScale, newTough / toughScale, SaoUiRenderer.GOLD);
            contentTop += 19;

            graphics.fill(statsX + 8, contentTop, statsX + statsWidth - 8, contentTop + 1, SaoUiRenderer.withAlpha(SaoUiRenderer.DIVIDER, anim));
            contentTop += 5;
        }

        // Scrollable armor piece detail list
        int footerY = panelTop + panelHeight - 16;
        int contentBottom = footerY - 4;
        int contentHeight = Math.max(1, contentBottom - contentTop);

        List<StatsEntry> entries = this.buildStatsEntries(displayLoadout, Math.max(1, innerW - 4));
        int totalHeight = 0;
        for (StatsEntry entry : entries) {
            totalHeight += entry.height;
        }
        this.maxStatsScroll = Math.max(0, totalHeight - contentHeight);
        this.statsScroll = Math.max(0, Math.min(this.statsScroll, this.maxStatsScroll));

        graphics.enableScissor(statsX + 4, contentTop, statsX + statsWidth - 4, contentBottom);
        int cursorY = contentTop - this.statsScroll;
        for (StatsEntry entry : entries) {
            if (entry.isDurabilityBar) {
                SaoUiRenderer.drawDurabilityBar(graphics, statsX + 10, cursorY + 1, Math.max(24, innerW - 6), 3, entry.durRem, entry.durMax);
            } else {
                graphics.drawString(this.font, entry.line, statsX + 10, cursorY, SaoUiRenderer.withAlpha(entry.color, anim), false);
            }
            cursorY += entry.height;
        }
        graphics.disableScissor();

        if (this.maxStatsScroll > 0) {
            int trackX = statsX + statsWidth - 5;
            int thumbHeight = Math.max(14, contentHeight * contentHeight / (contentHeight + this.maxStatsScroll));
            int thumbY = contentTop + (contentHeight - thumbHeight) * this.statsScroll / this.maxStatsScroll;
            graphics.fill(trackX, contentTop, trackX + 2, contentBottom, SaoUiRenderer.withAlpha(0x443A4452, anim));
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, SaoUiRenderer.withAlpha(SaoUiRenderer.GOLD, anim));
        }

        // Subtle footer strip inside stats window
        graphics.fill(statsX + 1, footerY - 2, statsX + statsWidth - 1, panelTop + panelHeight - 1, SaoUiRenderer.withAlpha(0x33222A35, anim));
        Component footer = this.maxStatsScroll > 0
                ? Component.translatable("screen.armorswapperx.stats_footer")
                : Component.translatable("screen.armorswapperx.wheel_hint");
        graphics.drawString(this.font, this.font.plainSubstrByWidth(footer.getString(), innerW), statsX + 9, footerY + 2,
                SaoUiRenderer.withAlpha(SaoUiRenderer.TEXT_MUTED, anim), false);

        if (!tooltipStack.isEmpty()) {
            graphics.renderTooltip(this.font, tooltipStack, mouseX, mouseY);
        }
    }

    private void renderBottomBar(GuiGraphics graphics, int mouseX, int mouseY, float anim) {
        // Bottom-left quick shortcut strip
        Component quickHint = Component.translatable("screen.armorswapperx.quick_hint");
        int hintW = this.font.width(quickHint) + 14;
        int hintY = this.height - LAYOUT_BUTTON_HEIGHT - 12;
        if (hintW + 16 < this.renameButtonX()) {
            graphics.fill(12, hintY, 12 + hintW, hintY + LAYOUT_BUTTON_HEIGHT, SaoUiRenderer.withAlpha(0xC01F2732, anim));
            SaoUiRenderer.drawBorder(graphics, 12, hintY, hintW, LAYOUT_BUTTON_HEIGHT, SaoUiRenderer.withAlpha(0x88627488, anim));
            graphics.drawString(this.font, quickHint, 19, hintY + 6, SaoUiRenderer.withAlpha(SaoUiRenderer.TEXT_LIGHT_MUTED, anim), false);
        }

        // Rename button
        int rx = this.renameButtonX();
        int ry = this.height - LAYOUT_BUTTON_HEIGHT - 12;
        boolean rHovered = mouseX >= rx && mouseX < rx + RENAME_BUTTON_WIDTH && mouseY >= ry && mouseY < ry + LAYOUT_BUTTON_HEIGHT;
        SaoUiRenderer.drawGlassButton(graphics, rx, ry, RENAME_BUTTON_WIDTH, LAYOUT_BUTTON_HEIGHT, anim, rHovered && this.hasLoadoutItem, this.hasLoadoutItem);
        Component renameTxt = Component.translatable("screen.armorswapperx.rename");
        graphics.drawString(
                this.font,
                renameTxt,
                rx + (RENAME_BUTTON_WIDTH - this.font.width(renameTxt)) / 2,
                ry + 6,
                SaoUiRenderer.withAlpha(!this.hasLoadoutItem ? 0xFF8C97A6 : (rHovered ? SaoUiRenderer.TEXT_DARK : SaoUiRenderer.TEXT_LIGHT), anim),
                !(rHovered && this.hasLoadoutItem)
        );

        // Simple / Detailed toggle button
        int lx = this.layoutButtonX();
        int ly = this.height - LAYOUT_BUTTON_HEIGHT - 12;
        boolean lHovered = mouseX >= lx && mouseX < lx + LAYOUT_BUTTON_WIDTH && mouseY >= ly && mouseY < ly + LAYOUT_BUTTON_HEIGHT;
        SaoUiRenderer.drawGlassButton(graphics, lx, ly, LAYOUT_BUTTON_WIDTH, LAYOUT_BUTTON_HEIGHT, anim, lHovered, true);
        Component label = Component.translatable(detailedLayout ? "screen.armorswapperx.layout_simple" : "screen.armorswapperx.layout_detailed");
        graphics.drawString(
                this.font,
                label,
                lx + (LAYOUT_BUTTON_WIDTH - this.font.width(label)) / 2,
                ly + 6,
                SaoUiRenderer.withAlpha(lHovered ? SaoUiRenderer.TEXT_DARK : SaoUiRenderer.TEXT_LIGHT, anim),
                !lHovered
        );
    }

    private void renderRenameDialog(GuiGraphics graphics, int mouseX, int mouseY) {
        int dialogWidth = Math.min(288, this.width - 24);
        int left = (this.width - dialogWidth) / 2;
        int top = (this.height - RENAME_DIALOG_HEIGHT) / 2;

        graphics.fill(0, 0, this.width, this.height, 0x99080E16);
        SaoUiRenderer.drawFrostedPanel(graphics, left, top, dialogWidth, RENAME_DIALOG_HEIGHT, 1.0F, true);
        SaoUiRenderer.drawDarkHeader(graphics, left, top, dialogWidth, 24, 1.0F, SaoUiRenderer.GOLD);
        SaoUiRenderer.drawDiamond(graphics, left + 12, top + 11.5F, 3.0F, SaoUiRenderer.GOLD_LIGHT);

        Component title = this.renameDialogMode == RENAME_DIALOG_SELECT
                ? Component.translatable("screen.armorswapperx.rename_select_title")
                : Component.translatable(
                        "screen.armorswapperx.rename_title",
                        this.getLoadoutShortLabel(this.renamingLoadout)
                );
        graphics.drawString(this.font, this.font.plainSubstrByWidth(title.getString(), dialogWidth - 32),
                left + 20, top + 8, SaoUiRenderer.TEXT_LIGHT, false);

        if (this.renameDialogMode == RENAME_DIALOG_SELECT) {
            int gap = 6;
            int buttonWidth = (dialogWidth - 32 - gap * (OPTION_COUNT - 1)) / OPTION_COUNT;
            int totalWidth = buttonWidth * OPTION_COUNT + gap * (OPTION_COUNT - 1);
            int startX = left + (dialogWidth - totalWidth) / 2;
            int buttonY = top + 44;
            for (int loadout = 0; loadout < OPTION_COUNT; ++loadout) {
                int buttonX = startX + loadout * (buttonWidth + gap);
                Component label = this.getLoadoutShortLabel(loadout);
                String visibleLabel = this.font.plainSubstrByWidth(label.getString(), buttonWidth - 10);
                boolean hov = mouseX >= buttonX && mouseX < buttonX + buttonWidth && mouseY >= buttonY && mouseY < buttonY + 30;
                SaoUiRenderer.drawCircleDialogButton(graphics, buttonX, buttonY, buttonWidth, 30, 1.0F, hov, true);
                graphics.drawString(this.font, visibleLabel, buttonX + (buttonWidth - this.font.width(visibleLabel)) / 2, buttonY + 11,
                        SaoUiRenderer.TEXT_DARK, false);
            }
            int cancelX = this.width / 2 - 36;
            int cancelY = top + 90;
            boolean hov = mouseX >= cancelX && mouseX < cancelX + 72 && mouseY >= cancelY && mouseY < cancelY + 20;
            SaoUiRenderer.drawCircleDialogButton(graphics, cancelX, cancelY, 72, 20, 1.0F, hov, false);
            Component cancelTxt = Component.translatable("screen.armorswapperx.cancel_rename");
            graphics.drawString(this.font, cancelTxt, cancelX + (72 - this.font.width(cancelTxt)) / 2, cancelY + 6,
                    hov ? 0xFFFFFFFF : SaoUiRenderer.TEXT_DARK, hov);
        } else {
            graphics.drawString(this.font, Component.translatable("screen.armorswapperx.loadout_name"),
                    left + 14, top + 33, SaoUiRenderer.TEXT_MUTED, false);

            int buttonY = top + 90;
            int cancelX = left + dialogWidth - 78;
            int saveX = cancelX - 72;
            boolean saveHov = mouseX >= saveX && mouseX < saveX + 64 && mouseY >= buttonY && mouseY < buttonY + 20;
            boolean cancelHov = mouseX >= cancelX && mouseX < cancelX + 64 && mouseY >= buttonY && mouseY < buttonY + 20;

            SaoUiRenderer.drawCircleDialogButton(graphics, saveX, buttonY, 64, 20, 1.0F, saveHov, true);
            Component saveTxt = Component.translatable("screen.armorswapperx.save_name");
            graphics.drawString(this.font, saveTxt, saveX + (64 - this.font.width(saveTxt)) / 2, buttonY + 6, SaoUiRenderer.TEXT_DARK, false);

            SaoUiRenderer.drawCircleDialogButton(graphics, cancelX, buttonY, 64, 20, 1.0F, cancelHov, false);
            Component cancelTxt = Component.translatable("screen.armorswapperx.cancel_rename");
            graphics.drawString(this.font, cancelTxt, cancelX + (64 - this.font.width(cancelTxt)) / 2, buttonY + 6,
                    cancelHov ? 0xFFFFFFFF : SaoUiRenderer.TEXT_DARK, cancelHov);
        }
    }

    private List<StatsEntry> buildStatsEntries(int loadout, int maxWidth) {
        List<StatsEntry> entries = new ArrayList<>();
        if (loadout < 0) {
            for (FormattedCharSequence line : this.font.split(Component.translatable("screen.armorswapperx.no_loadout_selected"), maxWidth)) {
                entries.add(StatsEntry.text(line, SaoUiRenderer.TEXT_MUTED, 11));
            }
            return entries;
        }
        for (int i = 0; i < ARMOR_SLOTS.length; ++i) {
            ItemStack armor = this.loadouts[loadout][i];
            String slotPrefix = Component.translatable("screen.armorswapperx.slot_" + ARMOR_SLOTS[i].getName()).getString();
            if (armor.isEmpty()) {
                String txt = slotPrefix + ": " + Component.translatable("screen.armorswapperx.empty").getString();
                for (FormattedCharSequence line : this.font.split(Component.literal(txt), maxWidth)) {
                    entries.add(StatsEntry.text(line, SaoUiRenderer.TEXT_MUTED, 11));
                }
                continue;
            }

            String header = slotPrefix + " · " + armor.getHoverName().getString();
            for (FormattedCharSequence line : this.font.split(Component.literal(header), maxWidth)) {
                entries.add(StatsEntry.text(line, SaoUiRenderer.TEXT_DARK, 10));
            }

            if (armor.isDamageableItem()) {
                int remaining = armor.getMaxDamage() - armor.getDamageValue();
                int percent = remaining * 100 / armor.getMaxDamage();
                entries.add(StatsEntry.bar(remaining, armor.getMaxDamage(), 6));
                int dColor = percent > 50 ? 0xFF2B8A0E : (percent > 20 ? 0xFFB07800 : 0xFFC62828);
                String dText = String.format(Locale.ROOT, "%d/%d (%d%%)", remaining, armor.getMaxDamage(), percent);
                entries.add(StatsEntry.text(Component.literal(dText).getVisualOrderText(), dColor, 10));
            }

            List<String> enchantments = new ArrayList<>();
            EnchantmentHelper.getEnchantments(armor).forEach((enchantment, level) ->
                    enchantments.add(enchantment.getFullname(level).getString())
            );
            if (!enchantments.isEmpty()) {
                Collections.sort(enchantments);
                String enchStr = String.join(", ", enchantments);
                for (FormattedCharSequence line : this.font.split(Component.literal(enchStr), maxWidth)) {
                    entries.add(StatsEntry.text(line, 0xFF5A379B, 10));
                }
            }
            entries.add(StatsEntry.spacer(4));
        }
        return entries;
    }

    private int getTotalDefense(int loadout) {
        if (loadout < 0 || loadout >= this.loadouts.length) {
            return 0;
        }
        int total = 0;
        for (ItemStack armor : this.loadouts[loadout]) {
            if (armor.getItem() instanceof ArmorItem armorItem) {
                total += armorItem.getDefense();
            }
        }
        return total;
    }

    private float getTotalToughness(int loadout) {
        if (loadout < 0 || loadout >= this.loadouts.length) {
            return 0.0F;
        }
        float total = 0.0F;
        for (ItemStack armor : this.loadouts[loadout]) {
            if (armor.getItem() instanceof ArmorItem armorItem) {
                total += armorItem.getToughness();
            }
        }
        return total;
    }

    private int getCurrentEquippedDefense() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0;
        }
        int total = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack equipped = minecraft.player.getItemBySlot(slot);
            if (equipped.getItem() instanceof ArmorItem armorItem) {
                total += armorItem.getDefense();
            }
        }
        return total;
    }

    private float getCurrentEquippedToughness() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0.0F;
        }
        float total = 0.0F;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack equipped = minecraft.player.getItemBySlot(slot);
            if (equipped.getItem() instanceof ArmorItem armorItem) {
                total += armorItem.getToughness();
            }
        }
        return total;
    }

    private int[] getLowestDurability(int loadout) {
        if (loadout < 0 || loadout >= this.loadouts.length) {
            return null;
        }
        float lowestRatio = 2.0F;
        int[] result = null;
        for (ItemStack armor : this.loadouts[loadout]) {
            if (armor.isDamageableItem() && armor.getMaxDamage() > 0) {
                int rem = armor.getMaxDamage() - armor.getDamageValue();
                float ratio = (float) rem / (float) armor.getMaxDamage();
                if (ratio < lowestRatio) {
                    lowestRatio = ratio;
                    result = new int[]{rem, armor.getMaxDamage()};
                }
            }
        }
        return result;
    }

    private Component getLoadoutShortLabel(int loadout) {
        String customName = this.loadoutNames[loadout];
        if (customName.isBlank()) {
            return Component.translatable("screen.armorswapperx.loadout_number", loadout + 1);
        }
        return Component.literal(customName);
    }

    private Component getLoadoutLabel(int loadout, boolean active) {
        String customName = this.loadoutNames[loadout];
        if (customName.isBlank()) {
            return Component.translatable(
                    active ? "screen.armorswapperx.active_loadout" : "screen.armorswapperx.loadout_number",
                    loadout + 1
            );
        }
        return active
                ? Component.translatable("screen.armorswapperx.named_active_loadout", customName)
                : Component.literal(customName);
    }

    private int getPreviewScale(int previewWidth, int previewHeight) {
        int heightScale = (previewHeight - 16) / 2;
        int widthScale = previewWidth - 18;
        return Math.max(12, Math.min(heightScale, widthScale));
    }

    private void renderPlayerPreview(GuiGraphics graphics, Minecraft minecraft, int centerX, int centerY, int scale, int mouseX, int mouseY, int hoveredLoadout) {
        ItemStack[] originalArmor = null;
        if (this.hasLoadoutItem && hoveredLoadout >= 0 && hoveredLoadout != this.activeLoadout) {
            originalArmor = new ItemStack[ARMOR_SLOTS.length];
            for (int i = 0; i < ARMOR_SLOTS.length; ++i) {
                int inventorySlot = ARMOR_SLOTS[i].getIndex();
                originalArmor[i] = minecraft.player.getInventory().armor.get(inventorySlot);
                minecraft.player.getInventory().armor.set(inventorySlot, this.loadouts[hoveredLoadout][i].copy());
            }
        }
        try {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    graphics,
                    centerX,
                    centerY,
                    scale,
                    (float) centerX - mouseX,
                    (float) (centerY - 50) - mouseY,
                    minecraft.player
            );
        } finally {
            if (originalArmor != null) {
                for (int i = 0; i < ARMOR_SLOTS.length; ++i) {
                    minecraft.player.getInventory().armor.set(ARMOR_SLOTS[i].getIndex(), originalArmor[i]);
                }
            }
        }
    }

    private Component getSwapWarning(int loadout) {
        if (loadout < 0) {
            return null;
        }
        if (!this.hasLoadoutItem) {
            return Component.translatable("message.armorswapperx.item_required");
        }
        if (loadout == this.activeLoadout) {
            return null;
        }
        if (this.isLoadoutEmpty(loadout)) {
            return Component.translatable("message.armorswapperx.empty_loadout");
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return null;
        }
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack equipped = minecraft.player.getItemBySlot(slot);
            if (!equipped.isEmpty() && EnchantmentHelper.hasBindingCurse(equipped)) {
                return Component.translatable("message.armorswapperx.binding_curse");
            }
        }

        if (this.activeLoadout < 0) {
            int occupiedSlots = 0;
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                if (!minecraft.player.getItemBySlot(slot).isEmpty()) {
                    occupiedSlots++;
                }
            }
            int freeSlots = 0;
            for (ItemStack stack : minecraft.player.getInventory().items) {
                if (stack.isEmpty()) {
                    freeSlots++;
                }
            }
            if (freeSlots < occupiedSlots) {
                return Component.translatable("message.armorswapperx.inventory_full");
            }
        }
        return null;
    }

    private boolean isLoadoutEmpty(int loadout) {
        for (ItemStack armor : this.loadouts[loadout]) {
            if (!armor.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private Component getLowDurabilityWarning(int loadout) {
        if (loadout < 0 || loadout >= this.loadouts.length) {
            return null;
        }
        for (ItemStack armor : this.loadouts[loadout]) {
            if (armor.isDamageableItem()
                    && (armor.getMaxDamage() - armor.getDamageValue()) * 100 / armor.getMaxDamage() <= 20) {
                return Component.translatable("screen.armorswapperx.low_durability_warning");
            }
        }
        return null;
    }

    private ItemStack getLoadoutIcon(int loadout) {
        for (ItemStack armor : this.loadouts[loadout]) {
            if (!armor.isEmpty()) {
                return armor;
            }
        }
        return ItemStack.EMPTY;
    }

    private int getHoveredLoadout(int mouseX, int mouseY) {
        for (int i = 0; i < OPTION_COUNT; ++i) {
            int x = detailedLayout ? this.detailPanelLeft() : this.optionX(i);
            int y = detailedLayout
                    ? this.detailPanelTop() + i * (DETAIL_ROW_HEIGHT + DETAIL_ROW_GAP)
                    : this.optionY(i);
            int width = detailedLayout ? this.detailLoadoutWidth() : OPTION_WIDTH;
            int height = detailedLayout ? DETAIL_ROW_HEIGHT : OPTION_HEIGHT;
            if (mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height) {
                return i;
            }
        }
        return -1;
    }

    private int layoutButtonX() {
        return this.width - LAYOUT_BUTTON_WIDTH - 12;
    }

    private int renameButtonX() {
        return this.layoutButtonX() - RENAME_BUTTON_GAP - RENAME_BUTTON_WIDTH;
    }

    private boolean isLayoutButton(double mouseX, double mouseY) {
        int x = this.layoutButtonX();
        int y = this.height - LAYOUT_BUTTON_HEIGHT - 12;
        return mouseX >= x && mouseX < x + LAYOUT_BUTTON_WIDTH
                && mouseY >= y && mouseY < y + LAYOUT_BUTTON_HEIGHT;
    }

    private boolean isRenameButton(double mouseX, double mouseY) {
        int x = this.renameButtonX();
        int y = this.height - LAYOUT_BUTTON_HEIGHT - 12;
        return mouseX >= x && mouseX < x + RENAME_BUTTON_WIDTH
                && mouseY >= y && mouseY < y + LAYOUT_BUTTON_HEIGHT;
    }

    private boolean isRenameDialogButton(double mouseX, double mouseY, boolean save) {
        int dialogWidth = Math.min(288, this.width - 24);
        int left = (this.width - dialogWidth) / 2;
        int top = (this.height - RENAME_DIALOG_HEIGHT) / 2;
        int cancelX = left + dialogWidth - 78;
        int x = save ? cancelX - 72 : cancelX;
        int y = top + 90;
        return mouseX >= x && mouseX < x + 64 && mouseY >= y && mouseY < y + 20;
    }

    private int getRenameSelection(double mouseX, double mouseY) {
        int dialogWidth = Math.min(288, this.width - 24);
        int left = (this.width - dialogWidth) / 2;
        int top = (this.height - RENAME_DIALOG_HEIGHT) / 2;
        int gap = 6;
        int buttonWidth = (dialogWidth - 32 - gap * (OPTION_COUNT - 1)) / OPTION_COUNT;
        int totalWidth = buttonWidth * OPTION_COUNT + gap * (OPTION_COUNT - 1);
        int startX = left + (dialogWidth - totalWidth) / 2;
        int buttonY = top + 44;
        if (mouseY < buttonY || mouseY >= buttonY + 30) {
            return -1;
        }
        for (int loadout = 0; loadout < OPTION_COUNT; ++loadout) {
            int buttonX = startX + loadout * (buttonWidth + gap);
            if (mouseX >= buttonX && mouseX < buttonX + buttonWidth) {
                return loadout;
            }
        }
        return -1;
    }

    private boolean isRenameSelectionCancel(double mouseX, double mouseY) {
        int x = this.width / 2 - 36;
        int y = (this.height - RENAME_DIALOG_HEIGHT) / 2 + 90;
        return mouseX >= x && mouseX < x + 72 && mouseY >= y && mouseY < y + 20;
    }

    private void openRenameDialog() {
        if (!this.hasLoadoutItem) {
            SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_ERROR.get(), 1.0F, 0.72F);
            return;
        }
        SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_CLICK.get(), 1.0F, 0.65F);
        this.renameDialogMode = RENAME_DIALOG_SELECT;
        this.renamingLoadout = -1;
        this.renameField.setVisible(false);
        this.renameField.active = false;
        this.renameField.setFocused(false);
    }

    private void beginRename(int loadout) {
        SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_CLICK.get(), 1.06F, 0.65F);
        this.renamingLoadout = loadout;
        this.renameDialogMode = RENAME_DIALOG_EDIT;
        this.renameField.setValue(this.loadoutNames[loadout]);
        this.renameField.setVisible(true);
        this.renameField.active = true;
        this.renameField.setFocused(true);
    }

    private void closeRenameDialog() {
        SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_CLOSE.get(), 1.08F, 0.50F);
        this.renameDialogMode = RENAME_DIALOG_CLOSED;
        this.renamingLoadout = -1;
        this.renameField.setVisible(false);
        this.renameField.active = false;
        this.renameField.setFocused(false);
        this.setFocused(null);
    }

    private void saveRename() {
        String name = this.renameField.getValue().trim();
        this.loadoutNames[this.renamingLoadout] = name;
        ArmorLoadoutNetwork.requestRenameLoadout(this.toolSlot, this.renamingLoadout, name);
        SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_RENAME_SAVE.get(), 1.0F, 0.72F);
        this.renameDialogMode = RENAME_DIALOG_CLOSED;
        this.renamingLoadout = -1;
        this.renameField.setVisible(false);
        this.renameField.active = false;
        this.renameField.setFocused(false);
        this.setFocused(null);
    }

    private void trySwapLoadout(int loadout) {
        if (loadout < 0 || loadout >= OPTION_COUNT) {
            return;
        }
        if (this.getSwapWarning(loadout) != null) {
            SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_ERROR.get(), 1.0F, 0.75F);
            return;
        }
        if (loadout == this.activeLoadout) {
            SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_CLICK.get(), 1.0F, 0.55F);
            this.onClose();
            return;
        }
        this.closingForSwap = true;
        ArmorLoadoutNetwork.requestSwap(loadout, this.toolSlot);
        this.onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.renameDialogMode == RENAME_DIALOG_SELECT) {
            if (button == 0) {
                int loadout = this.getRenameSelection(mouseX, mouseY);
                if (loadout >= 0) {
                    this.beginRename(loadout);
                    return true;
                }
                if (this.isRenameSelectionCancel(mouseX, mouseY)) {
                    this.closeRenameDialog();
                    return true;
                }
            }
            return true;
        }
        if (this.renameDialogMode == RENAME_DIALOG_EDIT) {
            if (button == 0 && this.isRenameDialogButton(mouseX, mouseY, true)) {
                this.saveRename();
                return true;
            }
            if (button == 0 && this.isRenameDialogButton(mouseX, mouseY, false)) {
                this.closeRenameDialog();
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button == 0) {
            if (this.isRenameButton(mouseX, mouseY)) {
                if (this.hasLoadoutItem) {
                    this.openRenameDialog();
                } else {
                    SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_ERROR.get(), 1.0F, 0.72F);
                    Minecraft minecraft = Minecraft.getInstance();
                    if (minecraft.player != null) {
                        minecraft.player.displayClientMessage(Component.translatable("message.armorswapperx.item_required"), true);
                    }
                }
                return true;
            }
            if (this.isLayoutButton(mouseX, mouseY)) {
                detailedLayout = !detailedLayout;
                SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_TAB.get(), detailedLayout ? 1.05F : 0.96F, 0.65F);
                return true;
            }

            int loadout = this.getHoveredLoadout((int) mouseX, (int) mouseY);
            if (loadout >= 0) {
                this.trySwapLoadout(loadout);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.renameDialogMode != RENAME_DIALOG_CLOSED) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                this.closeRenameDialog();
                return true;
            }
            if (this.renameDialogMode == RENAME_DIALOG_EDIT
                    && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
                this.saveRename();
                return true;
            }
            if (this.renameDialogMode == RENAME_DIALOG_EDIT) {
                this.renameField.keyPressed(keyCode, scanCode, modifiers);
            }
            return true;
        }
        // Quick number shortcuts [1], [2], [3] and [Tab] mode toggle
        if (keyCode == GLFW.GLFW_KEY_1 || keyCode == GLFW.GLFW_KEY_KP_1) {
            this.trySwapLoadout(0);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_2 || keyCode == GLFW.GLFW_KEY_KP_2) {
            this.trySwapLoadout(1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_3 || keyCode == GLFW.GLFW_KEY_KP_3) {
            this.trySwapLoadout(2);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_TAB) {
            detailedLayout = !detailedLayout;
            SaoUiRenderer.playUiSound(ArmorSwapperSounds.UI_TAB.get(), detailedLayout ? 1.05F : 0.96F, 0.65F);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.renameDialogMode == RENAME_DIALOG_EDIT) {
            return this.renameField.charTyped(codePoint, modifiers);
        }
        if (this.renameDialogMode == RENAME_DIALOG_SELECT) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.renameDialogMode != RENAME_DIALOG_CLOSED) {
            return true;
        }
        if (detailedLayout
                && mouseX >= this.detailStatsLeft()
                && mouseX < this.detailStatsLeft() + this.detailStatsWidth()
                && mouseY >= this.detailPanelTop()
                && mouseY < this.detailPanelTop() + this.detailPanelHeight()
                && this.maxStatsScroll > 0) {
            this.statsScroll = (int) Math.max(0, Math.min(this.maxStatsScroll, this.statsScroll - delta * 14));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private int detailPanelWidth() {
        return Math.max(1, Math.min(780, this.width - 28));
    }

    private int detailPanelLeft() {
        return (this.width - this.detailPanelWidth()) / 2;
    }

    private int detailPanelHeight() {
        return OPTION_COUNT * DETAIL_ROW_HEIGHT + (OPTION_COUNT - 1) * DETAIL_ROW_GAP;
    }

    private int detailPanelTop() {
        return (this.height - this.detailPanelHeight()) / 2 + 4;
    }

    private int detailLoadoutWidth() {
        return (this.detailPanelWidth() - 2 * DETAIL_PANEL_GAP) * 34 / 100;
    }

    private int detailPreviewWidth() {
        return (this.detailPanelWidth() - 2 * DETAIL_PANEL_GAP) * 26 / 100;
    }

    private int detailStatsLeft() {
        return this.detailPanelLeft() + this.detailLoadoutWidth() + DETAIL_PANEL_GAP + this.detailPreviewWidth() + DETAIL_PANEL_GAP;
    }

    private int detailStatsWidth() {
        return this.detailPanelLeft() + this.detailPanelWidth() - this.detailStatsLeft();
    }

    private int optionX(int index) {
        int centerX = this.width / 2;
        return switch (index) {
            case 0 -> centerX - OPTION_WIDTH / 2; // Top center
            case 1 -> centerX + 76;               // Bottom-right wing
            default -> centerX - 76 - OPTION_WIDTH; // Bottom-left wing
        };
    }

    private int optionY(int index) {
        int centerY = this.height / 2 + 4;
        return switch (index) {
            case 0 -> centerY - 106;
            default -> centerY + 34;
        };
    }

    private static final class StatsEntry {
        final FormattedCharSequence line;
        final int color;
        final int height;
        final boolean isDurabilityBar;
        final int durRem;
        final int durMax;

        private StatsEntry(FormattedCharSequence line, int color, int height, boolean isDurabilityBar, int durRem, int durMax) {
            this.line = line;
            this.color = color;
            this.height = height;
            this.isDurabilityBar = isDurabilityBar;
            this.durRem = durRem;
            this.durMax = durMax;
        }

        static StatsEntry text(FormattedCharSequence line, int color, int height) {
            return new StatsEntry(line, color, height, false, 0, 0);
        }

        static StatsEntry bar(int rem, int max, int height) {
            return new StatsEntry(FormattedCharSequence.EMPTY, 0, height, true, rem, max);
        }

        static StatsEntry spacer(int height) {
            return new StatsEntry(FormattedCharSequence.EMPTY, 0, height, false, 0, 0);
        }
    }
}
