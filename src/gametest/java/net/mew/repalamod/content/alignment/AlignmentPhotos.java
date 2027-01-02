package net.mew.repalamod.content.alignment;

import net.mew.repalamod.client.hub.AlignmentScreen;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.mew.repalamod.content.hub.Hub.Page;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.UUID;

/** The camps, the gear and the page of Order against Chaos, for the pictures. */
public final class AlignmentPhotos {
    private static BlockPos ground;

    private AlignmentPhotos() {}

    public static void server(ServerPlayer player, String name) {
        ServerLevel level = player.server.overworld();
        Profiles.change(player.server, Toggle.ALIGNMENT, true);
        if (ground == null) ground = player.blockPosition();
        switch (name) {
            case "order", "chaos", "order_in", "chaos_in" -> camp(level, player, name.startsWith("order") ? Alignment.ORDER : Alignment.CHAOS, name.endsWith("_in"));
            case "gear" -> gear(level, player);
            case "choice" -> level.getDataStorage().set("repalamod_alignment", fresh(player));
            default -> level.getDataStorage().set("repalamod_alignment", page(player));
        }
    }

    public static void client(Minecraft minecraft, String name, int step) {
        if (step == 20) minecraft.setScreen(name.equals("choice") || name.equals("page") ? new AlignmentScreen() : null);
    }

    private static void camp(ServerLevel level, ServerPlayer player, Alignment side, boolean inside) {
        BlockPos middle = new ChunkPos(ground.offset(side == Alignment.ORDER ? -320 : 320, 0, 700)).getMiddleBlockPosition(0);
        int floor = Camps.build(level, side, middle);
        if (inside) player.teleportTo(level, middle.getX() + 0.5, floor + 1, middle.getZ() + 7.5, 180, -12);
        else player.teleportTo(level, middle.getX() + 15.5, floor + 17, middle.getZ() + 20.5, 143, 36);
        player.getAbilities().flying = !inside;
        player.onUpdateAbilities();
    }

    private static void gear(ServerLevel level, ServerPlayer player) {
        BlockPos corner = ground.offset(0, 60, 40);
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-9, -1, -9), corner.offset(9, 6, 5))) level.setBlockAndUpdate(pos, (pos.getY() < corner.getY() || pos.getZ() == corner.getZ() + 5 ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState());
        for (int i = 0; i < 2; i++) {
            ArmorStand stand = new ArmorStand(level, corner.getX() + (i == 0 ? 2.5 : -1.5), corner.getY(), corner.getZ() - 1.5);
            stand.setYRot(180);
            var pieces = i == 0 ? List.of(ModItems.ORDER_HELMET, ModItems.ORDER_CHESTPLATE, ModItems.ORDER_LEGGINGS, ModItems.ORDER_BOOTS) : List.of(ModItems.CHAOS_HELMET, ModItems.CHAOS_CHESTPLATE, ModItems.CHAOS_LEGGINGS, ModItems.CHAOS_BOOTS);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int j = 0; j < 4; j++) stand.setItemSlot(slots[j], new ItemStack(pieces.get(j).get()));
            level.addFreshEntity(stand);
        }
        var props = List.of(ModBlocks.ORDER_FOUNTAIN, ModBlocks.CHAOS_GENERATOR, ModBlocks.CHAOS_TUBES);
        for (int i = 0; i < 3; i++) level.setBlockAndUpdate(corner.offset(5 - 5 * i, 0, 2), props.get(i).get().defaultBlockState());
        var banners = List.of(ModBlocks.ORDER_BANNER, ModBlocks.ORDER_SMALL_BANNER, ModBlocks.CHAOS_SMALL_BANNER, ModBlocks.CHAOS_BANNER);
        for (int i = 0; i < 4; i++) level.setBlockAndUpdate(corner.offset(5 - 3 * i, 4, 4), banners.get(i).get().defaultBlockState().setValue(CampPropBlock.FACING, Direction.NORTH));
        player.getInventory().clearContent();
        for (var item : List.of(ModItems.ORDER_VS_CHAOS_BOOK, ModItems.ORDER_NEXUS_SHARD, ModItems.CHAOS_NEXUS_SHARD)) player.getInventory().add(new ItemStack(item.get()));
        for (var block : List.of(ModBlocks.ORDER_NEXUS, ModBlocks.CHAOS_NEXUS, ModBlocks.ORDER_BANNER, ModBlocks.ORDER_FOUNTAIN, ModBlocks.CHAOS_GENERATOR, ModBlocks.CHAOS_TUBES)) player.getInventory().add(new ItemStack(block.get()));
        player.teleportTo(level, corner.getX() + 0.5, corner.getY() + 1.6, corner.getZ() - 7.5, 0, 8);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private static Alignments fresh(ServerPlayer player) {
        Alignments all = new Alignments();
        ChunkPos at = player.chunkPosition();
        all.place(new ChunkPos(at.x + Alignments.AWAY - 5, at.z));
        return all;
    }

    private static Alignments page(ServerPlayer player) {
        Alignments all = fresh(player);
        all.answer(player, new Ask(Page.ALIGNMENT, Action.JOIN, "", 0, 0));
        ChunkPos at = player.chunkPosition();
        for (int x = -3; x <= 3; x++) for (int z = -4; z <= 4; z++) if (Math.abs(x) + Math.abs(z) < 6) all.take(at.x + x, at.z + z, Alignment.ORDER);
        for (int x = 5; x <= 9; x++) for (int z = -6; z <= 3; z++) if (x - z > 3) all.take(at.x + x, at.z + z, Alignment.CHAOS);
        CompoundTag tag = all.save(new CompoundTag());
        ListTag scores = new ListTag();
        String[] names = {"Mewcat", "Alex", "Noor", "Kai"};
        for (int i = 0; i < names.length; i++) {
            CompoundTag score = new CompoundTag();
            UUID id = UUID.randomUUID();
            score.putUUID("Id", id);
            score.putString("Name", names[i]);
            score.putInt("Captures", 48 - 9 * i);
            scores.add(score);
            CompoundTag choice = new CompoundTag();
            choice.putUUID("Id", id);
            choice.putInt("Side", i % 2);
            tag.getList("Choices", 10).add(choice);
        }
        tag.put("Scores", scores);
        return Alignments.load(tag);
    }
}
