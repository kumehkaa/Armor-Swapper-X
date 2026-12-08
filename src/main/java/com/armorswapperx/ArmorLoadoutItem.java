/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.InteractionResultHolder
 *  net.minecraft.world.MenuProvider
 *  net.minecraft.world.SimpleMenuProvider
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.Item$Properties
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.TooltipFlag
 *  net.minecraft.world.level.Level
 *  net.minecraftforge.network.NetworkHooks
 */
package com.armorswapperx;

import com.armorswapperx.screen.ArmorLoadoutData;
import com.armorswapperx.screen.ArmorLoadoutMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

public class ArmorLoadoutItem
extends Item {
    public ArmorLoadoutItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            NetworkHooks.openScreen((ServerPlayer)serverPlayer, (MenuProvider)new SimpleMenuProvider((containerId, inventory, menuPlayer) -> new ArmorLoadoutMenu(containerId, inventory, stack), (Component)Component.translatable((String)"screen.armorswapperx.loadouts")), buffer -> buffer.writeBoolean(hand == InteractionHand.OFF_HAND));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        EquipmentSlot[] armorSlots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int activeLoadout = ArmorLoadoutData.getActiveLoadout(stack);
        for (int loadout = 0; loadout < 3; ++loadout) {
            ArrayList<Component> armorNames = new ArrayList<Component>();
            for (int slot = 0; slot < armorSlots.length; ++slot) {
                ItemStack armor = ArmorLoadoutData.get(stack, loadout, slot);
                if (armor.isEmpty() && loadout == activeLoadout) {
                    armor = ArmorLoadoutData.getActiveLoadoutItem(stack, slot);
                }
                if (armor.isEmpty()) continue;
                armorNames.add(armor.getHoverName());
            }
            Component contents = armorNames.isEmpty() ? Component.translatable("tooltip.armorswapperx.empty") : ArmorLoadoutItem.joinArmorNames(armorNames);
            String customName = ArmorLoadoutData.getLoadoutName(stack, loadout);
            Component loadoutLabel = customName.isEmpty()
                    ? Component.translatable("screen.armorswapperx.loadout_number", loadout + 1)
                    : Component.literal(customName);
            tooltip.add(loadoutLabel.copy().append(Component.literal(": ")).append(contents));
        }
    }

    private static Component joinArmorNames(List<Component> armorNames) {
        Component joined = armorNames.get(0);
        for (int i = 1; i < armorNames.size(); ++i) {
            joined = joined.copy().append((Component)Component.literal((String)", ")).append(armorNames.get(i));
        }
        return joined;
    }
}

