/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 *  net.minecraft.world.Container
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.SimpleContainer
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.player.Inventory
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.inventory.AbstractContainerMenu
 *  net.minecraft.world.inventory.ContainerData
 *  net.minecraft.world.inventory.MenuType
 *  net.minecraft.world.inventory.SimpleContainerData
 *  net.minecraft.world.inventory.Slot
 *  net.minecraft.world.item.ArmorItem
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 */
package com.armorswapperx.screen;

import com.armorswapperx.ArmorSwapperX;
import com.armorswapperx.screen.ArmorLoadoutData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ArmorLoadoutMenu
extends AbstractContainerMenu {
    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final SimpleContainer loadoutItems = new SimpleContainer(ARMOR_SLOTS.length);
    private final ContainerData menuData = new SimpleContainerData(2);
    private final ItemStack tool;
    private final int activeLoadout;

    public ArmorLoadoutMenu(int containerId, Inventory playerInventory, FriendlyByteBuf data) {
        this(containerId, playerInventory, playerInventory.player.getItemInHand(
                data.readBoolean() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));
    }

    public ArmorLoadoutMenu(int containerId, Inventory playerInventory, ItemStack tool) {
        super((MenuType)ArmorSwapperX.ARMOR_LOADOUT_MENU.get(), containerId);
        this.tool = tool;
        this.activeLoadout = this.getEffectiveActiveLoadout(playerInventory, tool);
        this.menuData.set(1, this.activeLoadout);
        this.loadSelectedLoadout();
        for (int i = 0; i < ARMOR_SLOTS.length; ++i) {
            final EquipmentSlot equipmentSlot = ARMOR_SLOTS[i];
            this.addSlot(new Slot((Container)this.loadoutItems, i, 44 + i * 36, 62){

                public boolean mayPlace(ItemStack stack) {
                    ArmorItem armor;
                    Item item;
                    return ArmorLoadoutMenu.this.getSelectedLoadout() != ArmorLoadoutMenu.this.activeLoadout && (item = stack.getItem()) instanceof ArmorItem && (armor = (ArmorItem)item).getEquipmentSlot() == equipmentSlot;
                }

                public boolean mayPickup(Player player) {
                    return ArmorLoadoutMenu.this.getSelectedLoadout() != ArmorLoadoutMenu.this.activeLoadout;
                }
            });
        }
        for (int row = 0; row < 3; ++row) {
            for (int column = 0; column < 9; ++column) {
                this.addSlot(new Slot((Container)playerInventory, column + row * 9 + 9, 27 + column * 18, 114 + row * 18));
            }
        }
        for (int column = 0; column < 9; ++column) {
            this.addSlot(new Slot((Container)playerInventory, column, 27 + column * 18, 172));
        }
        this.addDataSlots(this.menuData);
    }

    private int getEffectiveActiveLoadout(Inventory playerInventory, ItemStack tool) {
        int activeLoadout = ArmorLoadoutData.getActiveLoadout(tool);
        if (activeLoadout < 0) {
            return -1;
        }
        for (int i = 0; i < ARMOR_SLOTS.length; ++i) {
            if (!playerInventory.player.getItemBySlot(ARMOR_SLOTS[i]).isEmpty()
                    || !ArmorLoadoutData.getActiveLoadoutItem(tool, i).isEmpty()) {
                return activeLoadout;
            }
        }
        if (!playerInventory.player.level().isClientSide) {
            ArmorLoadoutData.setActiveLoadout(tool, -1);
            playerInventory.player.getInventory().setChanged();
        }
        return -1;
    }

    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId >= 3 || buttonId == this.getSelectedLoadout()) {
            return false;
        }
        this.saveSelectedLoadout();
        this.menuData.set(0, buttonId);
        this.loadSelectedLoadout();
        this.broadcastChanges();
        return true;
    }

    public boolean stillValid(Player player) {
        if (this.tool.isEmpty()) {
            return false;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack == this.tool) {
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack == this.tool) {
                return true;
            }
        }
        return false;
    }

    public ItemStack quickMoveStack(Player player, int index) {
        boolean moved;
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot sourceSlot = (Slot)this.slots.get(index);
        if (!sourceSlot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack source = sourceSlot.getItem();
        ItemStack original = source.copy();
        if (index < ARMOR_SLOTS.length) {
            moved = this.moveItemStackTo(source, ARMOR_SLOTS.length, this.slots.size(), true);
        } else {
            moved = false;
            for (int armorSlot = 0; armorSlot < ARMOR_SLOTS.length; ++armorSlot) {
                Slot target = (Slot)this.slots.get(armorSlot);
                if (target.hasItem() || !target.mayPlace(source) || !this.moveItemStackTo(source, armorSlot, armorSlot + 1, false)) continue;
                moved = true;
                break;
            }
            if (!moved && index < 31) {
                moved = this.moveItemStackTo(source, 31, this.slots.size(), false);
            } else if (!moved) {
                moved = this.moveItemStackTo(source, ARMOR_SLOTS.length, 31, false);
            }
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (source.isEmpty()) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        sourceSlot.onTake(player, source);
        return original;
    }

    public void removed(Player player) {
        if (!player.level().isClientSide) {
            this.saveSelectedLoadout();
        }
        super.removed(player);
    }

    public int getSelectedLoadout() {
        return this.menuData.get(0);
    }

    public int getActiveLoadout() {
        return this.menuData.get(1);
    }

    public boolean isViewingActiveLoadout() {
        return this.getSelectedLoadout() == this.getActiveLoadout();
    }

    private void loadSelectedLoadout() {
        for (int slot = 0; slot < ARMOR_SLOTS.length; ++slot) {
            this.loadoutItems.setItem(slot, ArmorLoadoutData.get(this.tool, this.getSelectedLoadout(), slot));
        }
    }

    private void saveSelectedLoadout() {
        for (int slot = 0; slot < ARMOR_SLOTS.length; ++slot) {
            ArmorLoadoutData.set(this.tool, this.getSelectedLoadout(), slot, this.loadoutItems.getItem(slot));
        }
    }
}

