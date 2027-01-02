package net.mew.repalamod.material;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.wood.ModBoatItem;
import net.mew.repalamod.content.wood.ModSigns;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

/** What the carpenter adds to a {@link WoodSet}: door, trapdoor, signs and boats. */
public record Joinery(String name, WoodType type, RegistryObject<Block> door, RegistryObject<Block> trapdoor, RegistryObject<Block> sign, RegistryObject<Block> wallSign, RegistryObject<Block> hangingSign, RegistryObject<Block> wallHangingSign, RegistryObject<Item> boat, RegistryObject<Item> chestBoat) {
    /** Trapdoors, signs and doors have the strength of the vanilla ones. */
    public static Joinery register(WoodSet set) {
        String name = set.name();
        WoodType type = WoodType.register(new WoodType(RepalamodMod.MODID + ":" + name, BlockSetType.OAK));
        RegistryObject<Block> door = ModBlocks.BLOCKS.register(name + "_door", () -> new DoorBlock(wood(3).noOcclusion().pushReaction(PushReaction.DESTROY), BlockSetType.OAK));
        ModBlocks.BLOCK_ITEMS.register(name + "_door", () -> new DoubleHighBlockItem(door.get(), new Item.Properties()));
        RegistryObject<Block> trapdoor = ModBlocks.BLOCKS.register(name + "_trapdoor", () -> new TrapDoorBlock(wood(3).noOcclusion().isValidSpawn((state, level, pos, entity) -> false), BlockSetType.OAK));
        ModBlocks.BLOCK_ITEMS.register(name + "_trapdoor", () -> new BlockItem(trapdoor.get(), new Item.Properties()));
        RegistryObject<Block> sign = ModBlocks.BLOCKS.register(name + "_sign", () -> new ModSigns.Standing(wood(1).noCollission().forceSolidOn(), type));
        RegistryObject<Block> wallSign = ModBlocks.BLOCKS.register(name + "_wall_sign", () -> new ModSigns.Wall(wood(1).noCollission().forceSolidOn().lootFrom(sign), type));
        ModBlocks.BLOCK_ITEMS.register(name + "_sign", () -> new SignItem(new Item.Properties().stacksTo(16), sign.get(), wallSign.get()));
        RegistryObject<Block> hangingSign = ModBlocks.BLOCKS.register(name + "_hanging_sign", () -> new ModSigns.Ceiling(wood(1).noCollission().forceSolidOn(), type));
        RegistryObject<Block> wallHangingSign = ModBlocks.BLOCKS.register(name + "_wall_hanging_sign", () -> new ModSigns.WallHanging(wood(1).noCollission().forceSolidOn().lootFrom(hangingSign), type));
        ModBlocks.BLOCK_ITEMS.register(name + "_hanging_sign", () -> new HangingSignItem(hangingSign.get(), wallHangingSign.get(), new Item.Properties().stacksTo(16)));
        RegistryObject<Item> boat = ModBlocks.BLOCK_ITEMS.register(name + "_boat", () -> new ModBoatItem(new Item.Properties().stacksTo(1), name, false));
        RegistryObject<Item> chestBoat = ModBlocks.BLOCK_ITEMS.register(name + "_chest_boat", () -> new ModBoatItem(new Item.Properties().stacksTo(1), name, true));
        return new Joinery(name, type, door, trapdoor, sign, wallSign, hangingSign, wallHangingSign, boat, chestBoat);
    }

    private static Properties wood(float strength) {
        return Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).sound(SoundType.WOOD).strength(strength);
    }
}
