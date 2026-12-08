/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraftforge.api.distmarker.Dist
 *  net.minecraftforge.event.TickEvent$ClientTickEvent
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.armorswapperx.client;

import com.armorswapperx.client.ArmorLoadoutClientEvents;
import com.armorswapperx.network.ArmorLoadoutNetwork;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="armorswapperx", value={Dist.CLIENT})
public final class ArmorLoadoutForgeEvents {
    private ArmorLoadoutForgeEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Minecraft minecraft = Minecraft.getInstance();
            if (ArmorLoadoutClientEvents.OPEN_WHEEL.consumeClick() && minecraft.player != null && minecraft.screen == null) {
                ArmorLoadoutNetwork.requestWheelData(ArmorLoadoutClientEvents.getSelectedLoadoutSlot());
            }
            if (ArmorLoadoutClientEvents.QUICK_UNEQUIP.consumeClick() && minecraft.player != null && minecraft.screen == null) {
                ArmorLoadoutNetwork.requestQuickUnequip(ArmorLoadoutClientEvents.getSelectedLoadoutSlot());
            }
        }
    }
}

