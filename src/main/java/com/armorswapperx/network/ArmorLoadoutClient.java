/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.world.item.ItemStack
 */
package com.armorswapperx.network;

import com.armorswapperx.client.ArmorLoadoutWheelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

public final class ArmorLoadoutClient {
    private ArmorLoadoutClient() {
    }

    public static void openWheel(boolean hasLoadoutItem, int toolSlot, int activeLoadout, ItemStack[][] loadouts, String[] names) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.screen == null) {
            minecraft.setScreen((Screen)new ArmorLoadoutWheelScreen(hasLoadoutItem, toolSlot, activeLoadout, loadouts, names));
        }
    }
}

