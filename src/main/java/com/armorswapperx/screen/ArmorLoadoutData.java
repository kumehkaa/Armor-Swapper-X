/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.ListTag
 *  net.minecraft.nbt.Tag
 *  net.minecraft.world.item.ItemStack
 */
package com.armorswapperx.screen;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public final class ArmorLoadoutData {
    private static final String LOADOUTS_TAG = "Loadouts";
    private static final String LOADOUT_NAMES_TAG = "LoadoutNames";
    private static final String ACTIVE_LOADOUT_TAG = "ActiveLoadout";
    private static final String ACTIVE_LOADOUT_ITEMS_TAG = "ActiveLoadoutItems";
    public static final int LOADOUT_COUNT = 3;
    private static final int ARMOR_SLOT_COUNT = 4;

    private ArmorLoadoutData() {
    }

    public static ItemStack get(ItemStack tool, int loadout, int armorSlot) {
        String key;
        CompoundTag tag = tool.getTag();
        if (tag == null || loadout < 0 || loadout >= 3 || armorSlot < 0 || armorSlot >= 4) {
            return ItemStack.EMPTY;
        }
        ListTag loadouts = tag.getList(LOADOUTS_TAG, 10);
        if (loadout >= loadouts.size()) {
            return ItemStack.EMPTY;
        }
        CompoundTag entry = loadouts.getCompound(loadout);
        return entry.contains(key = Integer.toString(armorSlot), 10) ? ItemStack.of((CompoundTag)entry.getCompound(key)) : ItemStack.EMPTY;
    }

    public static void set(ItemStack tool, int loadout, int armorSlot, ItemStack armor) {
        ListTag loadouts = ArmorLoadoutData.getLoadouts(tool);
        CompoundTag entry = loadouts.getCompound(loadout);
        String key = Integer.toString(armorSlot);
        if (armor.isEmpty()) {
            entry.remove(key);
        } else {
            entry.put(key, (Tag)armor.save(new CompoundTag()));
        }
        loadouts.set(loadout, (Tag)entry);
        tool.getOrCreateTag().put(LOADOUTS_TAG, (Tag)loadouts);
    }

    public static boolean isLoadoutEmpty(ItemStack tool, int loadout) {
        if (loadout < 0 || loadout >= LOADOUT_COUNT) {
            return true;
        }
        for (int armorSlot = 0; armorSlot < ARMOR_SLOT_COUNT; ++armorSlot) {
            if (!ArmorLoadoutData.get(tool, loadout, armorSlot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static String getLoadoutName(ItemStack tool, int loadout) {
        CompoundTag tag = tool.getTag();
        if (tag == null || loadout < 0 || loadout >= LOADOUT_COUNT) {
            return "";
        }
        return tag.getCompound(LOADOUT_NAMES_TAG).getString(Integer.toString(loadout));
    }

    public static void setLoadoutName(ItemStack tool, int loadout, String name) {
        if (loadout < 0 || loadout >= LOADOUT_COUNT) {
            return;
        }
        String normalized = name.trim();
        if (normalized.codePointCount(0, normalized.length()) > 32) {
            normalized = normalized.substring(0, normalized.offsetByCodePoints(0, 32));
        }
        CompoundTag tag = tool.getOrCreateTag();
        CompoundTag names = tag.getCompound(LOADOUT_NAMES_TAG);
        String key = Integer.toString(loadout);
        if (normalized.isEmpty()) {
            names.remove(key);
        } else {
            names.putString(key, normalized);
        }
        tag.put(LOADOUT_NAMES_TAG, names);
    }

    public static int getActiveLoadout(ItemStack tool) {
        CompoundTag tag = tool.getTag();
        if (tag == null || !tag.contains(ACTIVE_LOADOUT_TAG, 3)) {
            return -1;
        }
        int loadout = tag.getInt(ACTIVE_LOADOUT_TAG);
        return loadout >= 0 && loadout < 3 ? loadout : -1;
    }

    public static void setActiveLoadout(ItemStack tool, int loadout) {
        tool.getOrCreateTag().putInt(ACTIVE_LOADOUT_TAG, loadout);
    }

    public static ItemStack getActiveLoadoutItem(ItemStack tool, int armorSlot) {
        String key;
        if (armorSlot < 0 || armorSlot >= 4 || tool.getTag() == null) {
            return ItemStack.EMPTY;
        }
        CompoundTag items = tool.getTag().getCompound(ACTIVE_LOADOUT_ITEMS_TAG);
        return items.contains(key = Integer.toString(armorSlot), 10) ? ItemStack.of((CompoundTag)items.getCompound(key)) : ItemStack.EMPTY;
    }

    public static void setActiveLoadoutItem(ItemStack tool, int armorSlot, ItemStack armor) {
        CompoundTag tag = tool.getOrCreateTag();
        CompoundTag items = tag.getCompound(ACTIVE_LOADOUT_ITEMS_TAG);
        String key = Integer.toString(armorSlot);
        if (armor.isEmpty()) {
            items.remove(key);
        } else {
            items.put(key, (Tag)armor.save(new CompoundTag()));
        }
        tag.put(ACTIVE_LOADOUT_ITEMS_TAG, (Tag)items);
    }

    private static ListTag getLoadouts(ItemStack tool) {
        CompoundTag tag = tool.getOrCreateTag();
        ListTag loadouts = tag.getList(LOADOUTS_TAG, 10);
        while (loadouts.size() < 3) {
            loadouts.add(new CompoundTag());
        }
        tag.put(LOADOUTS_TAG, (Tag)loadouts);
        return loadouts;
    }
}

