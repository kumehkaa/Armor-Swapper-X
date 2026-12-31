package com.armorswapperx;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ArmorSwapperSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ArmorSwapperX.MOD_ID);

    public static final RegistryObject<SoundEvent> UI_OPEN = register("ui_open");
    public static final RegistryObject<SoundEvent> UI_CLOSE = register("ui_close");
    public static final RegistryObject<SoundEvent> UI_HOVER = register("ui_hover");
    public static final RegistryObject<SoundEvent> UI_CLICK = register("ui_click");
    public static final RegistryObject<SoundEvent> UI_TAB = register("ui_tab");
    public static final RegistryObject<SoundEvent> UI_EQUIP = register("ui_equip");
    public static final RegistryObject<SoundEvent> UI_UNEQUIP = register("ui_unequip");
    public static final RegistryObject<SoundEvent> UI_ERROR = register("ui_error");
    public static final RegistryObject<SoundEvent> UI_RENAME_SAVE = register("ui_rename_save");

    private ArmorSwapperSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        ResourceLocation id = new ResourceLocation(ArmorSwapperX.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
