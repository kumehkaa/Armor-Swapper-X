package com.armorswapperx.client;

import com.armorswapperx.network.ArmorLoadoutNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.lwjgl.glfw.GLFW;

public class ArmorLoadoutWheelScreen extends Screen {
    private static final int OPTION_COUNT = 3;
    private static final int OPTION_WIDTH = 64;
    private static final int OPTION_HEIGHT = 32;
    private static final int DETAIL_ROW_HEIGHT = 52;
    private static final int DETAIL_ROW_GAP = 10;
    private static final int DETAIL_PANEL_GAP = 10;
    private static final int LAYOUT_BUTTON_WIDTH = 96;
    private static final int LAYOUT_BUTTON_HEIGHT = 20;
    private static final int RENAME_BUTTON_WIDTH = 76;
    private static final int RENAME_BUTTON_GAP = 6;
    private static final int RENAME_DIALOG_HEIGHT = 120;
    private static final int RENAME_DIALOG_CLOSED = 0;
    private static final int RENAME_DIALOG_SELECT = 1;
    private static final int RENAME_DIALOG_EDIT = 2;
    private static final double RADIUS = 128.0;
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
        int dialogWidth = Math.min(280, this.width - 24);
        int dialogLeft = (this.width - dialogWidth) / 2;
        int dialogTop = (this.height - RENAME_DIALOG_HEIGHT) / 2;
        this.renameField = new EditBox(
                this.font,
                dialogLeft + 8,
                dialogTop + 34,
                dialogWidth - 16,
                20,
                Component.translatable("screen.armorswapperx.loadout_name")
        );
        this.renameField.setMaxLength(32);
        this.renameField.setVisible(false);
        this.renameField.active = false;
        this.addRenderableWidget(this.renameField);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        int hoveredLoadout = this.getHoveredLoadout(mouseX, mouseY);
        if (detailedLayout) {
            this.renderDetailedLayout(graphics, mouseX, mouseY, hoveredLoadout);
        } else {
            this.renderSimpleLayout(graphics, mouseX, mouseY, hoveredLoadout);
        }

        this.renderRenameButton(graphics, mouseX, mouseY);
        this.renderLayoutButton(graphics, mouseX, mouseY);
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

    private void renderSimpleLayout(GuiGraphics graphics, int mouseX, int mouseY, int hoveredLoadout) {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player != null) {
            int previewWidth = 76;
            int previewHeight = 110;
            int previewTop = centerY - previewHeight / 2;
            graphics.fill(centerX - previewWidth / 2, previewTop, centerX + previewWidth / 2, previewTop + previewHeight, -451273694);
            this.renderPlayerPreview(
                    graphics,
                    minecraft,
                    centerX,
                    previewTop + previewHeight - 5,
                    this.getPreviewScale(previewWidth, previewHeight),
                    mouseX,
                    mouseY,
                    hoveredLoadout
            );
        }

        graphics.drawCenteredString(this.font, this.title, centerX, centerY - 72, -1);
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
        int statusColor = blockedWarning != null || !this.hasLoadoutItem
                ? -65536
                : this.getLowDurabilityWarning(hoveredLoadout) != null ? -5632 : -4603702;
        graphics.drawCenteredString(this.font, status, centerX, centerY + 58, statusColor);

        for (int i = 0; i < OPTION_COUNT; ++i) {
            int x = this.optionX(i);
            int y = this.optionY(i);
            boolean hovered = i == hoveredLoadout;
            boolean active = i == this.activeLoadout;
            if (active) {
                this.drawBorder(graphics, x - 2, y - 2, OPTION_WIDTH + 4, OPTION_HEIGHT + 4, -2578097);
            }
            graphics.fill(x, y, x + OPTION_WIDTH, y + OPTION_HEIGHT, hovered ? -2054590 : -449298871);

            ItemStack icon = this.getLoadoutIcon(i);
            Component label = this.getLoadoutLabel(i, active);
            String visibleLabel = this.font.plainSubstrByWidth(label.getString(), OPTION_WIDTH - 4);
            graphics.drawCenteredString(this.font, visibleLabel, x + OPTION_WIDTH / 2, y + 2, active ? -2578097 : hovered ? -15263459 : -1);
            if (icon.isEmpty()) {
                graphics.drawCenteredString(
                        this.font,
                        Component.translatable("screen.armorswapperx.loadout_number", i + 1),
                        x + OPTION_WIDTH / 2,
                        y + 14,
                        hovered ? -15263459 : -1
                );
            } else {
                graphics.renderItem(icon, x + 24, y + 12);
                if (hovered) {
                    graphics.renderTooltip(this.font, icon, mouseX, mouseY);
                }
            }
        }
    }

    private void renderDetailedLayout(GuiGraphics graphics, int mouseX, int mouseY, int hoveredLoadout) {
        int panelLeft = this.detailPanelLeft();
        int panelTop = this.detailPanelTop();
        int panelHeight = this.detailPanelHeight();
        int loadoutWidth = this.detailLoadoutWidth();
        int previewX = panelLeft + loadoutWidth + DETAIL_PANEL_GAP;
        int previewWidth = this.detailPreviewWidth();
        int previewHeight = panelHeight;
        int statsX = previewX + previewWidth + DETAIL_PANEL_GAP;
        int statsWidth = panelLeft + this.detailPanelWidth() - statsX;

        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelTop - 18, -1);

        ItemStack tooltipStack = ItemStack.EMPTY;
        for (int i = 0; i < OPTION_COUNT; ++i) {
            int x = panelLeft;
            int y = panelTop + i * (DETAIL_ROW_HEIGHT + DETAIL_ROW_GAP);
            boolean selected = i == hoveredLoadout;
            boolean active = i == this.activeLoadout;

            graphics.fill(x, y, x + loadoutWidth, y + DETAIL_ROW_HEIGHT, selected ? -2054590 : -449298871);
            if (active) {
                this.drawBorder(graphics, x, y, loadoutWidth, DETAIL_ROW_HEIGHT, -2578097);
            }

            Component label = this.getLoadoutLabel(i, active);
            String visibleLabel = this.font.plainSubstrByWidth(label.getString(), Math.max(1, loadoutWidth - 16));
            graphics.drawString(this.font, visibleLabel, x + 8, y + 7, active ? -2578097 : -1);

            int iconSize = 20;
            int iconGap = 2;
            int iconsWidth = ARMOR_SLOTS.length * iconSize + (ARMOR_SLOTS.length - 1) * iconGap;
            int iconX = x + loadoutWidth - iconsWidth - 8;
            int iconY = y + DETAIL_ROW_HEIGHT - iconSize - 5;
            for (int slot = 0; slot < ARMOR_SLOTS.length; ++slot) {
                int itemX = iconX + slot * (iconSize + iconGap);
                graphics.fill(itemX - 1, iconY - 1, itemX + iconSize + 1, iconY + iconSize + 1, -15657702);
                graphics.fill(itemX, iconY, itemX + iconSize, iconY + iconSize, -14012359);
                ItemStack armor = this.loadouts[i][slot];
                if (!armor.isEmpty()) {
                    graphics.renderItem(armor, itemX + 2, iconY + 2);
                    if (mouseX >= itemX && mouseX < itemX + iconSize && mouseY >= iconY && mouseY < iconY + iconSize) {
                        tooltipStack = armor;
                    }
                }
            }
        }

        graphics.fill(previewX, panelTop, previewX + previewWidth, panelTop + panelHeight, -451273694);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            this.renderPlayerPreview(
                    graphics,
                    minecraft,
                    previewX + previewWidth / 2,
                    panelTop + previewHeight - 8,
                    this.getPreviewScale(previewWidth, previewHeight),
                    mouseX,
                    mouseY,
                    hoveredLoadout
            );
        }

        graphics.fill(statsX, panelTop, statsX + statsWidth, panelTop + panelHeight, -449298871);
        graphics.fill(statsX, panelTop, statsX + statsWidth, panelTop + 22, -15395563);
        graphics.drawString(
                this.font,
                Component.translatable("screen.armorswapperx.stats_title").withStyle(ChatFormatting.AQUA),
                statsX + 8,
                panelTop + 7,
                -1
        );

        Component blockedWarning = hoveredLoadout >= 0
                ? this.getSwapWarning(hoveredLoadout)
                : this.hasLoadoutItem ? null : Component.translatable("message.armorswapperx.item_required");
        int displayLoadout = hoveredLoadout >= 0 ? hoveredLoadout : this.activeLoadout;
        Component warning = blockedWarning;
        if (warning == null) {
            warning = this.getLowDurabilityWarning(displayLoadout);
        }
        List<Component> statsLines = this.getStatsLines(displayLoadout);
        int contentTop = panelTop + 27;
        if (warning != null) {
            graphics.drawWordWrap(this.font, warning, statsX + 8, contentTop, Math.max(1, statsWidth - 16),
                    blockedWarning == null ? -5632 : -65536);
            contentTop += 22;
        }

        int footerY = panelTop + panelHeight - 17;
        int contentBottom = footerY - 5;
        int contentHeight = Math.max(1, contentBottom - contentTop);
        int lineHeight = 12;
        List<net.minecraft.util.FormattedCharSequence> wrappedLines = new ArrayList<>();
        for (Component line : statsLines) {
            wrappedLines.addAll(this.font.split(line, Math.max(1, statsWidth - 16)));
        }
        int totalContentHeight = wrappedLines.size() * lineHeight;
        this.maxStatsScroll = Math.max(0, totalContentHeight - contentHeight);
        this.statsScroll = Math.max(0, Math.min(this.statsScroll, this.maxStatsScroll));
        Component footer = this.maxStatsScroll > 0
                ? Component.translatable("screen.armorswapperx.stats_footer")
                : Component.translatable("screen.armorswapperx.wheel_hint");
        graphics.drawString(this.font, footer, statsX + 8, footerY, -4603702);

        graphics.enableScissor(statsX + 4, contentTop, statsX + statsWidth - 4, contentBottom);
        for (int i = 0; i < wrappedLines.size(); ++i) {
            graphics.drawString(this.font, wrappedLines.get(i), statsX + 8, contentTop + i * lineHeight - this.statsScroll, -1);
        }
        graphics.disableScissor();

        if (this.maxStatsScroll > 0) {
            int trackX = statsX + statsWidth - 4;
            int thumbHeight = Math.max(12, contentHeight * contentHeight / (contentHeight + this.maxStatsScroll));
            int thumbY = contentTop + (contentHeight - thumbHeight) * this.statsScroll / this.maxStatsScroll;
            graphics.fill(trackX, contentTop, trackX + 2, contentBottom, -15657702);
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, -2578097);
        }
        if (!tooltipStack.isEmpty()) {
            graphics.renderTooltip(this.font, tooltipStack, mouseX, mouseY);
        }
    }

    private List<Component> getStatsLines(int loadout) {
        List<Component> lines = new ArrayList<>();
        if (loadout < 0) {
            lines.add(Component.translatable("screen.armorswapperx.no_loadout_selected").withStyle(ChatFormatting.GRAY));
            return lines;
        }

        int armorPoints = 0;
        float toughness = 0.0F;
        for (ItemStack armor : this.loadouts[loadout]) {
            if (armor.getItem() instanceof ArmorItem armorItem) {
                armorPoints += armorItem.getDefense();
                toughness += armorItem.getToughness();
            }
        }
        lines.add(this.labelValue(
                "screen.armorswapperx.stats_armor_label",
                Integer.toString(armorPoints),
                ChatFormatting.GOLD,
                ChatFormatting.WHITE
        ));
        lines.add(this.labelValue(
                "screen.armorswapperx.stats_toughness_label",
                String.format(Locale.ROOT, "%.1f", toughness),
                ChatFormatting.AQUA,
                ChatFormatting.WHITE
        ));
        int currentArmorPoints = 0;
        float currentToughness = 0.0F;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack equipped = minecraft.player.getItemBySlot(slot);
                if (equipped.getItem() instanceof ArmorItem armorItem) {
                    currentArmorPoints += armorItem.getDefense();
                    currentToughness += armorItem.getToughness();
                }
            }
        }
        int armorDelta = armorPoints - currentArmorPoints;
        float toughnessDelta = toughness - currentToughness;
        lines.add(this.labelValue(
                "screen.armorswapperx.stats_armor_change_label",
                String.format(Locale.ROOT, "%+d", armorDelta),
                ChatFormatting.GRAY,
                this.getDeltaColor(armorDelta)
        ));
        lines.add(this.labelValue(
                "screen.armorswapperx.stats_toughness_change_label",
                String.format(Locale.ROOT, "%+.1f", toughnessDelta),
                ChatFormatting.GRAY,
                this.getDeltaColor(toughnessDelta)
        ));

        for (int i = 0; i < ARMOR_SLOTS.length; ++i) {
            ItemStack armor = this.loadouts[loadout][i];
            Component slotName = Component.translatable("screen.armorswapperx.slot_" + ARMOR_SLOTS[i].getName());
            if (armor.isEmpty()) {
                lines.add(slotName.copy()
                        .withStyle(ChatFormatting.AQUA)
                        .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.translatable("screen.armorswapperx.empty").withStyle(ChatFormatting.GRAY)));
                continue;
            }

            lines.add(slotName.copy()
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(armor.getHoverName().copy().withStyle(ChatFormatting.WHITE)));
            if (armor.isDamageableItem()) {
                int remaining = armor.getMaxDamage() - armor.getDamageValue();
                int percent = remaining * 100 / armor.getMaxDamage();
                ChatFormatting durabilityColor = percent > 50
                        ? ChatFormatting.GREEN
                        : percent > 20 ? ChatFormatting.YELLOW : ChatFormatting.RED;
                lines.add(this.labelValue(
                        "screen.armorswapperx.stats_durability_label",
                        String.format(Locale.ROOT, "%d/%d (%d%%)", remaining, armor.getMaxDamage(), percent),
                        ChatFormatting.GRAY,
                        durabilityColor
                ));
            }

            List<String> enchantments = new ArrayList<>();
            EnchantmentHelper.getEnchantments(armor).forEach((enchantment, level) ->
                    enchantments.add(enchantment.getFullname(level).getString())
            );
            Collections.sort(enchantments);
            lines.add(this.labelValue(
                    "screen.armorswapperx.stats_enchantments_label",
                    enchantments.isEmpty()
                            ? Component.translatable("screen.armorswapperx.no_enchantments").getString()
                            : String.join(", ", enchantments),
                    ChatFormatting.LIGHT_PURPLE,
                    enchantments.isEmpty() ? ChatFormatting.GRAY : ChatFormatting.GREEN
            ));
        }
        return lines;
    }

    private Component labelValue(String labelKey, String value, ChatFormatting labelColor, ChatFormatting valueColor) {
        return Component.translatable(labelKey)
                .withStyle(labelColor)
                .append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(value).withStyle(valueColor));
    }

    private ChatFormatting getDeltaColor(float delta) {
        return delta > 0.0F ? ChatFormatting.GREEN : delta < 0.0F ? ChatFormatting.RED : ChatFormatting.GRAY;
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
        int heightScale = (previewHeight - 12) / 2;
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
                    (float)centerX - mouseX,
                    (float)(centerY - 50) - mouseY,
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

    private void renderLayoutButton(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = this.layoutButtonX();
        int y = this.height - LAYOUT_BUTTON_HEIGHT - 12;
        boolean hovered = mouseX >= x && mouseX < x + LAYOUT_BUTTON_WIDTH && mouseY >= y && mouseY < y + LAYOUT_BUTTON_HEIGHT;
        graphics.fill(x, y, x + LAYOUT_BUTTON_WIDTH, y + LAYOUT_BUTTON_HEIGHT, hovered ? -2054590 : -449298871);
        Component label = Component.translatable(detailedLayout ? "screen.armorswapperx.layout_simple" : "screen.armorswapperx.layout_detailed");
        graphics.drawCenteredString(this.font, label, x + LAYOUT_BUTTON_WIDTH / 2, y + 6, hovered ? -15263459 : -1);
    }

    private void renderRenameButton(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = this.renameButtonX();
        int y = this.height - LAYOUT_BUTTON_HEIGHT - 12;
        boolean hovered = mouseX >= x && mouseX < x + RENAME_BUTTON_WIDTH && mouseY >= y && mouseY < y + LAYOUT_BUTTON_HEIGHT;
        int color = !this.hasLoadoutItem ? -10790053 : hovered ? -2054590 : -449298871;
        graphics.fill(x, y, x + RENAME_BUTTON_WIDTH, y + LAYOUT_BUTTON_HEIGHT, color);
        graphics.drawCenteredString(
                this.font,
                Component.translatable("screen.armorswapperx.rename"),
                x + RENAME_BUTTON_WIDTH / 2,
                y + 6,
                !this.hasLoadoutItem ? -7366490 : hovered ? -15263459 : -1
        );
    }

    private void renderRenameDialog(GuiGraphics graphics, int mouseX, int mouseY) {
        int dialogWidth = Math.min(280, this.width - 24);
        int left = (this.width - dialogWidth) / 2;
        int top = (this.height - RENAME_DIALOG_HEIGHT) / 2;
        graphics.fill(0, 0, this.width, this.height, -1073741824);
        graphics.fill(left, top, left + dialogWidth, top + RENAME_DIALOG_HEIGHT, -15394529);
        this.drawBorder(graphics, left, top, dialogWidth, RENAME_DIALOG_HEIGHT, -2578097);
        Component title = this.renameDialogMode == RENAME_DIALOG_SELECT
                ? Component.translatable("screen.armorswapperx.rename_select_title")
                : Component.translatable(
                        "screen.armorswapperx.rename_title",
                        this.getLoadoutLabel(this.renamingLoadout, this.renamingLoadout == this.activeLoadout)
                );
        graphics.drawCenteredString(
                this.font,
                title,
                this.width / 2,
                top + 8,
                -1
        );

        if (this.renameDialogMode == RENAME_DIALOG_SELECT) {
            int gap = 4;
            int buttonWidth = (dialogWidth - 32) / OPTION_COUNT;
            int totalWidth = buttonWidth * OPTION_COUNT + gap * (OPTION_COUNT - 1);
            int startX = left + (dialogWidth - totalWidth) / 2;
            int buttonY = top + 46;
            for (int loadout = 0; loadout < OPTION_COUNT; ++loadout) {
                int buttonX = startX + loadout * (buttonWidth + gap);
                Component label = this.getLoadoutLabel(loadout, loadout == this.activeLoadout);
                String visibleLabel = this.font.plainSubstrByWidth(label.getString(), buttonWidth - 6);
                this.drawRenameDialogButton(
                        graphics,
                        buttonX,
                        buttonY,
                        buttonWidth,
                        28,
                        Component.literal(visibleLabel),
                        mouseX >= buttonX && mouseX < buttonX + buttonWidth && mouseY >= buttonY && mouseY < buttonY + 28
                );
            }
            int cancelX = this.width / 2 - 30;
            int cancelY = top + 84;
            this.drawRenameDialogButton(
                    graphics,
                    cancelX,
                    cancelY,
                    60,
                    20,
                    Component.translatable("screen.armorswapperx.cancel_rename"),
                    mouseX >= cancelX && mouseX < cancelX + 60 && mouseY >= cancelY && mouseY < cancelY + 20
            );
        } else {
            int buttonY = top + 86;
            int cancelX = left + dialogWidth - 68;
            int saveX = cancelX - 64;
            this.drawRenameDialogButton(graphics, saveX, buttonY, 60, 20, Component.translatable("screen.armorswapperx.save_name"),
                    mouseX >= saveX && mouseX < saveX + 60 && mouseY >= buttonY && mouseY < buttonY + 20);
            this.drawRenameDialogButton(graphics, cancelX, buttonY, 60, 20, Component.translatable("screen.armorswapperx.cancel_rename"),
                    mouseX >= cancelX && mouseX < cancelX + 60 && mouseY >= buttonY && mouseY < buttonY + 20);
        }
    }

    private void drawRenameDialogButton(GuiGraphics graphics, int x, int y, int width, int height, Component label, boolean hovered) {
        graphics.fill(x, y, x + width, y + height, hovered ? -2054590 : -449298871);
        graphics.drawCenteredString(this.font, label, x + width / 2, y + (height - 8) / 2, hovered ? -15263459 : -1);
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
        int dialogWidth = Math.min(280, this.width - 24);
        int left = (this.width - dialogWidth) / 2;
        int top = (this.height - RENAME_DIALOG_HEIGHT) / 2;
        int cancelX = left + dialogWidth - 68;
        int x = save ? cancelX - 64 : cancelX;
        int width = 60;
        int y = top + 86;
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + 20;
    }

    private int getRenameSelection(double mouseX, double mouseY) {
        int dialogWidth = Math.min(280, this.width - 24);
        int left = (this.width - dialogWidth) / 2;
        int top = (this.height - RENAME_DIALOG_HEIGHT) / 2;
        int gap = 4;
        int buttonWidth = (dialogWidth - 32) / OPTION_COUNT;
        int totalWidth = buttonWidth * OPTION_COUNT + gap * (OPTION_COUNT - 1);
        int startX = left + (dialogWidth - totalWidth) / 2;
        int buttonY = top + 46;
        if (mouseY < buttonY || mouseY >= buttonY + 28) {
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
        int x = this.width / 2 - 30;
        int y = (this.height - RENAME_DIALOG_HEIGHT) / 2 + 84;
        return mouseX >= x && mouseX < x + 60 && mouseY >= y && mouseY < y + 20;
    }

    private void openRenameDialog() {
        if (!this.hasLoadoutItem) {
            return;
        }
        this.renameDialogMode = RENAME_DIALOG_SELECT;
        this.renamingLoadout = -1;
        this.renameField.setVisible(false);
        this.renameField.active = false;
        this.renameField.setFocused(false);
    }

    private void beginRename(int loadout) {
        this.renamingLoadout = loadout;
        this.renameDialogMode = RENAME_DIALOG_EDIT;
        this.renameField.setValue(this.loadoutNames[loadout]);
        this.renameField.setVisible(true);
        this.renameField.active = true;
        this.renameField.setFocused(true);
    }

    private void closeRenameDialog() {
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
        this.closeRenameDialog();
    }

    private void drawBorder(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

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
                    Minecraft minecraft = Minecraft.getInstance();
                    if (minecraft.player != null) {
                        minecraft.player.displayClientMessage(Component.translatable("message.armorswapperx.item_required"), true);
                    }
                }
                return true;
            }
            if (this.isLayoutButton(mouseX, mouseY)) {
                detailedLayout = !detailedLayout;
                return true;
            }

            int loadout = this.getHoveredLoadout((int)mouseX, (int)mouseY);
            if (loadout >= 0) {
                if (this.getSwapWarning(loadout) != null) {
                    return true;
                }
                ArmorLoadoutNetwork.requestSwap(loadout, this.toolSlot);
                this.onClose();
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
            this.statsScroll = (int)Math.max(0, Math.min(this.maxStatsScroll, this.statsScroll - delta * 12));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private int detailPanelWidth() {
        return Math.max(1, Math.min(840, this.width - 24));
    }

    private int detailPanelLeft() {
        return (this.width - this.detailPanelWidth()) / 2;
    }

    private int detailPanelHeight() {
        return OPTION_COUNT * DETAIL_ROW_HEIGHT + (OPTION_COUNT - 1) * DETAIL_ROW_GAP;
    }

    private int detailPanelTop() {
        return (this.height - this.detailPanelHeight()) / 2;
    }

    private int detailLoadoutWidth() {
        return (this.detailPanelWidth() - 2 * DETAIL_PANEL_GAP) * 32 / 100;
    }

    private int detailPreviewWidth() {
        return (this.detailPanelWidth() - 2 * DETAIL_PANEL_GAP) * 25 / 100;
    }

    private int detailStatsLeft() {
        return this.detailPanelLeft() + this.detailLoadoutWidth() + DETAIL_PANEL_GAP + this.detailPreviewWidth() + DETAIL_PANEL_GAP;
    }

    private int detailStatsWidth() {
        return this.detailPanelLeft() + this.detailPanelWidth() - this.detailStatsLeft();
    }

    private int optionX(int index) {
        return (int)((double)this.width / 2.0 + Math.cos((double)index * Math.PI * 2.0 / OPTION_COUNT - 1.5707963267948966) * RADIUS - OPTION_WIDTH / 2.0);
    }

    private int optionY(int index) {
        return (int)((double)this.height / 2.0 + Math.sin((double)index * Math.PI * 2.0 / OPTION_COUNT - 1.5707963267948966) * RADIUS - OPTION_HEIGHT / 2.0);
    }
}
