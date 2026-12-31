/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.inventory.MenuType
 *  net.minecraft.world.item.CreativeModeTabs
 *  net.minecraft.world.item.Item
 *  net.minecraftforge.common.extensions.IForgeMenuType
 *  net.minecraftforge.event.BuildCreativeModeTabContentsEvent
 *  net.minecraftforge.eventbus.api.IEventBus
 *  net.minecraftforge.fml.common.Mod
 *  net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext
 *  net.minecraftforge.registries.DeferredRegister
 *  net.minecraftforge.registries.ForgeRegistries
 *  net.minecraftforge.registries.IForgeRegistry
 *  net.minecraftforge.registries.RegistryObject
 */
package com.armorswapperx;

import com.armorswapperx.ArmorLoadoutItem;
import com.armorswapperx.network.ArmorLoadoutNetwork;
import com.armorswapperx.screen.ArmorLoadoutMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

@Mod(value="armorswapperx")
public class ArmorSwapperX {
    public static final String MOD_ID = "armorswapperx";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ITEMS, (String)"armorswapperx");
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.MENU_TYPES, (String)"armorswapperx");
    public static final RegistryObject<Item> ARMOR_LOADOUT = ITEMS.register("armor_loadout", ArmorLoadoutItem::new);
    public static final RegistryObject<MenuType<ArmorLoadoutMenu>> ARMOR_LOADOUT_MENU = MENUS.register("armor_loadout", () -> IForgeMenuType.create(ArmorLoadoutMenu::new));

    public ArmorSwapperX() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modEventBus);
        MENUS.register(modEventBus);
        ArmorSwapperSounds.register(modEventBus);
        modEventBus.addListener(this::addCreativeItems);
        ArmorLoadoutNetwork.register();
    }

    private void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ARMOR_LOADOUT);
        }
    }
}

