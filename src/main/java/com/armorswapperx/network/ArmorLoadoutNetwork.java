/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 *  net.minecraft.network.chat.Component
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.enchantment.EnchantmentHelper
 *  net.minecraftforge.api.distmarker.Dist
 *  net.minecraftforge.fml.DistExecutor
 *  net.minecraftforge.network.NetworkEvent$Context
 *  net.minecraftforge.network.NetworkRegistry
 *  net.minecraftforge.network.PacketDistributor
 *  net.minecraftforge.network.simple.SimpleChannel
 */
package com.armorswapperx.network;

import com.armorswapperx.ArmorLoadoutItem;
import com.armorswapperx.ArmorSwapperSounds;
import com.armorswapperx.network.ArmorLoadoutClient;
import com.armorswapperx.screen.ArmorLoadoutData;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ArmorLoadoutNetwork {
    public static final int OFFHAND_SLOT = -2;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };
    private static final String PROTOCOL_VERSION = "5";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel((ResourceLocation)new ResourceLocation("armorswapperx", "main"), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);

    private ArmorLoadoutNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, SwapLoadoutPacket.class, SwapLoadoutPacket::encode, SwapLoadoutPacket::decode, SwapLoadoutPacket::handle);
        CHANNEL.registerMessage(1, WheelDataRequestPacket.class, WheelDataRequestPacket::encode, WheelDataRequestPacket::decode, WheelDataRequestPacket::handle);
        CHANNEL.registerMessage(2, WheelDataPacket.class, WheelDataPacket::encode, WheelDataPacket::decode, WheelDataPacket::handle);
        CHANNEL.registerMessage(3, QuickUnequipPacket.class, QuickUnequipPacket::encode, QuickUnequipPacket::decode, QuickUnequipPacket::handle);
        CHANNEL.registerMessage(4, RenameLoadoutPacket.class, RenameLoadoutPacket::encode, RenameLoadoutPacket::decode, RenameLoadoutPacket::handle);
    }

    public static void requestSwap(int loadout, int toolSlot) {
        CHANNEL.sendToServer((Object)new SwapLoadoutPacket(loadout, toolSlot));
    }

    public static void requestWheelData(int toolSlot) {
        CHANNEL.sendToServer((Object)new WheelDataRequestPacket(toolSlot));
    }

    public static void requestQuickUnequip(int toolSlot) {
        CHANNEL.sendToServer((Object)new QuickUnequipPacket(toolSlot));
    }

    public static void requestRenameLoadout(int toolSlot, int loadout, String name) {
        CHANNEL.sendToServer((Object)new RenameLoadoutPacket(toolSlot, loadout, name));
    }

    private static void sendWheelData(ServerPlayer player, int toolSlot) {
        ItemStack tool = ArmorLoadoutNetwork.getLoadoutItem(player, toolSlot);
        int activeLoadout = tool.isEmpty() ? -1 : ArmorLoadoutData.getActiveLoadout(tool);
        ItemStack[][] loadouts = new ItemStack[3][4];
        String[] names = new String[3];
        for (int loadout = 0; loadout < loadouts.length; ++loadout) {
            names[loadout] = tool.isEmpty() ? "" : ArmorLoadoutData.getLoadoutName(tool, loadout);
            for (int armorSlot = 0; armorSlot < loadouts[loadout].length; ++armorSlot) {
                if (tool.isEmpty()) {
                    loadouts[loadout][armorSlot] = ItemStack.EMPTY;
                } else if (loadout == activeLoadout) {
                    loadouts[loadout][armorSlot] = player.getItemBySlot(ARMOR_SLOTS[armorSlot]).copy();
                } else {
                    loadouts[loadout][armorSlot] = ArmorLoadoutData.get(tool, loadout, armorSlot);
                }
            }
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), (Object)new WheelDataPacket(!tool.isEmpty(), toolSlot, activeLoadout, loadouts, names));
    }

    private static void renameLoadout(ServerPlayer player, int toolSlot, int loadout, String name) {
        if (loadout < 0 || loadout >= ArmorLoadoutData.LOADOUT_COUNT) {
            return;
        }
        ItemStack tool = ArmorLoadoutNetwork.getLoadoutItem(player, toolSlot);
        if (tool.isEmpty()) {
            return;
        }
        ArmorLoadoutData.setLoadoutName(tool, loadout, name);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }

    private static void swapLoadout(ServerPlayer player, int loadout, int toolSlot) {
        int i;
        if (loadout < 0 || loadout >= 3) {
            return;
        }
        ItemStack tool = ArmorLoadoutNetwork.getLoadoutItem(player, toolSlot);
        if (tool.isEmpty()) {
            player.displayClientMessage((Component)Component.translatable((String)"message.armorswapperx.item_required"), true);
            player.playNotifySound(ArmorSwapperSounds.UI_ERROR.get(), SoundSource.PLAYERS, 0.75F, 1.0F);
            return;
        }
        EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int activeLoadout = ArmorLoadoutData.getActiveLoadout(tool);
        if (activeLoadout == loadout) {
            return;
        }
        if (ArmorLoadoutData.isLoadoutEmpty(tool, loadout)) {
            player.displayClientMessage((Component)Component.translatable("message.armorswapperx.empty_loadout"), true);
            player.playNotifySound(ArmorSwapperSounds.UI_ERROR.get(), SoundSource.PLAYERS, 0.75F, 1.0F);
            return;
        }
        for (EquipmentSlot slot : slots) {
            ItemStack equipped = player.getItemBySlot(slot);
            if (!equipped.isEmpty() && EnchantmentHelper.hasBindingCurse(equipped)) {
                player.displayClientMessage((Component)Component.translatable("message.armorswapperx.binding_curse"), true);
                player.playNotifySound(ArmorSwapperSounds.UI_ERROR.get(), SoundSource.PLAYERS, 0.75F, 1.0F);
                return;
            }
        }
        ItemStack[] replacements = new ItemStack[slots.length];
        for (i = 0; i < slots.length; ++i) {
            replacements[i] = ArmorLoadoutData.get(tool, loadout, i);
        }
        if (activeLoadout < 0) {
            int occupiedSlots = 0;
            for (EquipmentSlot slot : slots) {
                if (player.getItemBySlot(slot).isEmpty()) continue;
                ++occupiedSlots;
            }
            int freeSlots = 0;
            for (ItemStack stack : player.getInventory().items) {
                if (!stack.isEmpty()) continue;
                ++freeSlots;
            }
            if (freeSlots < occupiedSlots) {
                player.displayClientMessage((Component)Component.translatable((String)"message.armorswapperx.inventory_full"), true);
                player.playNotifySound(ArmorSwapperSounds.UI_ERROR.get(), SoundSource.PLAYERS, 0.75F, 1.0F);
                return;
            }
        }
        for (i = 0; i < slots.length; ++i) {
            ItemStack equipped = player.getItemBySlot(slots[i]);
            if (activeLoadout < 0) {
                if (!equipped.isEmpty()) {
                    player.getInventory().add(equipped.copy());
                }
            } else if (!equipped.isEmpty()) {
                ArmorLoadoutData.set(tool, activeLoadout, i, equipped);
            } else {
                ItemStack previouslyEquipped = ArmorLoadoutData.getActiveLoadoutItem(tool, i);
                ItemStack recovered = ArmorLoadoutNetwork.takeMatchingInventoryItem(player, previouslyEquipped);
                ArmorLoadoutData.set(tool, activeLoadout, i, recovered);
            }
            ArmorLoadoutData.set(tool, loadout, i, ItemStack.EMPTY);
            ArmorLoadoutData.setActiveLoadoutItem(tool, i, replacements[i]);
            player.setItemSlot(slots[i], replacements[i]);
        }
        ArmorLoadoutData.setActiveLoadout(tool, loadout);
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ArmorSwapperSounds.UI_EQUIP.get(), SoundSource.PLAYERS, 0.85F, 1.0F);
    }

    private static void quickUnequip(ServerPlayer player, int toolSlot) {
        int activeLoadout;
        ItemStack tool = ArmorLoadoutNetwork.getLoadoutItem(player, toolSlot);
        int n = activeLoadout = tool.isEmpty() ? -1 : ArmorLoadoutData.getActiveLoadout(tool);
        if (activeLoadout < 0) {
            player.displayClientMessage((Component)Component.translatable((String)"message.armorswapperx.no_active_loadout"), true);
            player.playNotifySound(ArmorSwapperSounds.UI_ERROR.get(), SoundSource.PLAYERS, 0.75F, 1.0F);
            return;
        }
        EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int returnedArmor = 0;
        boolean hasBindingCurse = false;
        for (int i = 0; i < slots.length; ++i) {
            EquipmentSlot slot = slots[i];
            ItemStack equipped = player.getItemBySlot(slot);
            if (!equipped.isEmpty()) {
                if (EnchantmentHelper.hasBindingCurse((ItemStack)equipped)) {
                    hasBindingCurse = true;
                    continue;
                }
                ArmorLoadoutData.set(tool, activeLoadout, i, equipped);
                ArmorLoadoutData.setActiveLoadoutItem(tool, i, ItemStack.EMPTY);
                player.setItemSlot(slot, ItemStack.EMPTY);
                ++returnedArmor;
                continue;
            }
            ItemStack expected = ArmorLoadoutData.getActiveLoadoutItem(tool, i);
            ItemStack recovered = ArmorLoadoutNetwork.takeMatchingInventoryItem(player, expected);
            if (recovered.isEmpty()) continue;
            ArmorLoadoutData.set(tool, activeLoadout, i, recovered);
            ArmorLoadoutData.setActiveLoadoutItem(tool, i, ItemStack.EMPTY);
            ++returnedArmor;
        }
        if (returnedArmor == 0) {
            if (hasBindingCurse) {
                player.displayClientMessage((Component)Component.translatable((String)"message.armorswapperx.binding_curse"), true);
            } else {
                player.displayClientMessage((Component)Component.translatable((String)"message.armorswapperx.no_armor_to_unequip"), true);
            }
            player.playNotifySound(ArmorSwapperSounds.UI_ERROR.get(), SoundSource.PLAYERS, 0.75F, 1.0F);
            return;
        }
        boolean armorStillEquipped = false;
        for (EquipmentSlot slot : slots) {
            if (player.getItemBySlot(slot).isEmpty()) continue;
            armorStillEquipped = true;
            break;
        }
        if (!armorStillEquipped) {
            ArmorLoadoutData.setActiveLoadout(tool, -1);
        }
        if (hasBindingCurse) {
            player.displayClientMessage((Component)Component.translatable((String)"message.armorswapperx.binding_curse"), true);
        }
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ArmorSwapperSounds.UI_UNEQUIP.get(), SoundSource.PLAYERS, 0.85F, 1.0F);
    }

    private static ItemStack takeMatchingInventoryItem(ServerPlayer player, ItemStack expected) {
        if (expected.isEmpty()) {
            return ItemStack.EMPTY;
        }
        for (int slot = 0; slot < player.getInventory().items.size(); ++slot) {
            ItemStack candidate = (ItemStack)player.getInventory().items.get(slot);
            if (!ItemStack.isSameItemSameTags((ItemStack)candidate, (ItemStack)expected)) continue;
            player.getInventory().items.set(slot, ItemStack.EMPTY);
            return candidate;
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack getLoadoutItem(ServerPlayer player, int toolSlot) {
        if (toolSlot == OFFHAND_SLOT) {
            ItemStack stack = player.getInventory().offhand.get(0);
            return stack.getItem() instanceof ArmorLoadoutItem ? stack : ItemStack.EMPTY;
        }
        if (toolSlot < 0 || toolSlot >= player.getInventory().items.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = player.getInventory().items.get(toolSlot);
        return stack.getItem() instanceof ArmorLoadoutItem ? stack : ItemStack.EMPTY;
    }

    private static class SwapLoadoutPacket {
        private final int loadout;
        private final int toolSlot;

        private SwapLoadoutPacket(int loadout, int toolSlot) {
            this.loadout = loadout;
            this.toolSlot = toolSlot;
        }

        private static void encode(SwapLoadoutPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.loadout);
            buffer.writeVarInt(packet.toolSlot);
        }

        private static SwapLoadoutPacket decode(FriendlyByteBuf buffer) {
            return new SwapLoadoutPacket(buffer.readVarInt(), buffer.readVarInt());
        }

        private static void handle(SwapLoadoutPacket packet, Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context networkContext = context.get();
            networkContext.enqueueWork(() -> {
                ServerPlayer player = networkContext.getSender();
                if (player != null) {
                    ArmorLoadoutNetwork.swapLoadout(player, packet.loadout, packet.toolSlot);
                }
            });
            networkContext.setPacketHandled(true);
        }
    }

    private static class WheelDataRequestPacket {
        private final int toolSlot;

        private WheelDataRequestPacket(int toolSlot) {
            this.toolSlot = toolSlot;
        }

        private static void encode(WheelDataRequestPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.toolSlot);
        }

        private static WheelDataRequestPacket decode(FriendlyByteBuf buffer) {
            return new WheelDataRequestPacket(buffer.readVarInt());
        }

        private static void handle(WheelDataRequestPacket packet, Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context networkContext = context.get();
            networkContext.enqueueWork(() -> {
                ServerPlayer player = networkContext.getSender();
                if (player != null) {
                    ArmorLoadoutNetwork.sendWheelData(player, packet.toolSlot);
                }
            });
            networkContext.setPacketHandled(true);
        }
    }

    private static class WheelDataPacket {
        private final boolean hasLoadoutItem;
        private final int toolSlot;
        private final int activeLoadout;
        private final ItemStack[][] loadouts;
        private final String[] names;

        private WheelDataPacket(boolean hasLoadoutItem, int toolSlot, int activeLoadout, ItemStack[][] loadouts, String[] names) {
            this.hasLoadoutItem = hasLoadoutItem;
            this.toolSlot = toolSlot;
            this.activeLoadout = activeLoadout;
            this.loadouts = loadouts;
            this.names = names;
        }

        private static void encode(WheelDataPacket packet, FriendlyByteBuf buffer) {
            buffer.writeBoolean(packet.hasLoadoutItem);
            buffer.writeVarInt(packet.toolSlot);
            buffer.writeVarInt(packet.activeLoadout);
            for (String name : packet.names) {
                buffer.writeUtf(name, 32);
            }
            for (ItemStack[] loadout : packet.loadouts) {
                for (ItemStack armor : loadout) {
                    buffer.writeItem(armor);
                }
            }
        }

        private static WheelDataPacket decode(FriendlyByteBuf buffer) {
            boolean hasLoadoutItem = buffer.readBoolean();
            int toolSlot = buffer.readVarInt();
            int activeLoadout = buffer.readVarInt();
            String[] names = new String[3];
            for (int loadout = 0; loadout < names.length; ++loadout) {
                names[loadout] = buffer.readUtf(32);
            }
            ItemStack[][] loadouts = new ItemStack[3][4];
            for (int loadout = 0; loadout < loadouts.length; ++loadout) {
                for (int armorSlot = 0; armorSlot < loadouts[loadout].length; ++armorSlot) {
                    loadouts[loadout][armorSlot] = buffer.readItem();
                }
            }
            return new WheelDataPacket(hasLoadoutItem, toolSlot, activeLoadout, loadouts, names);
        }

        private static void handle(WheelDataPacket packet, Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context networkContext = context.get();
            networkContext.enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ArmorLoadoutClient.openWheel(packet.hasLoadoutItem, packet.toolSlot, packet.activeLoadout, packet.loadouts, packet.names)));
            networkContext.setPacketHandled(true);
        }
    }

    private static class RenameLoadoutPacket {
        private final int toolSlot;
        private final int loadout;
        private final String name;

        private RenameLoadoutPacket(int toolSlot, int loadout, String name) {
            this.toolSlot = toolSlot;
            this.loadout = loadout;
            this.name = name;
        }

        private static void encode(RenameLoadoutPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.toolSlot);
            buffer.writeVarInt(packet.loadout);
            buffer.writeUtf(packet.name, 32);
        }

        private static RenameLoadoutPacket decode(FriendlyByteBuf buffer) {
            return new RenameLoadoutPacket(buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(32));
        }

        private static void handle(RenameLoadoutPacket packet, Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context networkContext = context.get();
            networkContext.enqueueWork(() -> {
                ServerPlayer player = networkContext.getSender();
                if (player != null) {
                    ArmorLoadoutNetwork.renameLoadout(player, packet.toolSlot, packet.loadout, packet.name);
                }
            });
            networkContext.setPacketHandled(true);
        }
    }

    private static class QuickUnequipPacket {
        private final int toolSlot;

        private QuickUnequipPacket(int toolSlot) {
            this.toolSlot = toolSlot;
        }

        private static void encode(QuickUnequipPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.toolSlot);
        }

        private static QuickUnequipPacket decode(FriendlyByteBuf buffer) {
            return new QuickUnequipPacket(buffer.readVarInt());
        }

        private static void handle(QuickUnequipPacket packet, Supplier<NetworkEvent.Context> context) {
            NetworkEvent.Context networkContext = context.get();
            networkContext.enqueueWork(() -> {
                ServerPlayer player = networkContext.getSender();
                if (player != null) {
                    ArmorLoadoutNetwork.quickUnequip(player, packet.toolSlot);
                }
            });
            networkContext.setPacketHandled(true);
        }
    }
}

