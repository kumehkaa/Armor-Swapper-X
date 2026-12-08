/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.KeyMapping
 *  net.minecraft.client.gui.screens.MenuScreens
 *  net.minecraft.world.inventory.MenuType
 *  net.minecraftforge.api.distmarker.Dist
 *  net.minecraftforge.client.event.RegisterKeyMappingsEvent
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber$Bus
 *  net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent
 */
package com.armorswapperx.client;

import com.armorswapperx.ArmorSwapperX;
import com.armorswapperx.ArmorLoadoutItem;
import com.armorswapperx.client.ArmorLoadoutScreen;
import com.armorswapperx.network.ArmorLoadoutNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid="armorswapperx", bus=Mod.EventBusSubscriber.Bus.MOD, value={Dist.CLIENT})
public class ArmorLoadoutClientEvents {
    public static final int NO_LOADOUT_SLOT = -1;
    public static final int OFFHAND_SLOT = ArmorLoadoutNetwork.OFFHAND_SLOT;
    static final KeyMapping OPEN_WHEEL = new KeyMapping("key.armorswapperx.open_wheel", 295, "key.categories.armorswapperx");
    static final KeyMapping QUICK_UNEQUIP = new KeyMapping("key.armorswapperx.quick_unequip", -1, "key.categories.armorswapperx");

    private ArmorLoadoutClientEvents() {
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_WHEEL);
        event.register(QUICK_UNEQUIP);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register((MenuType)((MenuType)ArmorSwapperX.ARMOR_LOADOUT_MENU.get()), ArmorLoadoutScreen::new));
    }

    public static int getSelectedLoadoutSlot() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return NO_LOADOUT_SLOT;
        }
        Inventory inventory = minecraft.player.getInventory();
        ItemStack mainHand = inventory.getSelected();
        if (mainHand.getItem() instanceof ArmorLoadoutItem) {
            return inventory.selected;
        }
        if (inventory.offhand.get(0).getItem() instanceof ArmorLoadoutItem) {
            return OFFHAND_SLOT;
        }
        for (int slot = 0; slot < inventory.items.size(); ++slot) {
            if (inventory.items.get(slot).getItem() instanceof ArmorLoadoutItem) {
                return slot;
            }
        }
        return NO_LOADOUT_SLOT;
    }
}

