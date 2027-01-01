package net.mew.repalamod.content.cave;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** A geode of the caves. A cracker or a crusher opens its shell, then it is thrown, and breaks to give what is inside. */
public class GeodeItem extends Item {
    public enum Rarity {
        COMMON(ChatFormatting.GREEN), RARE(ChatFormatting.AQUA), EPIC(ChatFormatting.LIGHT_PURPLE), LEGENDARY(ChatFormatting.RED);

        private final ChatFormatting color;

        Rarity(ChatFormatting color) {
            this.color = color;
        }

        Item opened() {
            return (switch (this) {
                case COMMON -> ModItems.OPENED_COMMON_GEODE;
                case RARE -> ModItems.OPENED_RARE_GEODE;
                case EPIC -> ModItems.OPENED_EPIC_GEODE;
                case LEGENDARY -> ModItems.OPENED_LEGENDARY_GEODE;
            }).get();
        }

        private SoundEvent sound() {
            return (switch (this) {
                case COMMON -> ModSounds.GEODE_COMMON;
                case RARE -> ModSounds.GEODE_RARE;
                case EPIC -> ModSounds.GEODE_EPIC;
                case LEGENDARY -> ModSounds.GEODE_LEGENDARY;
            }).get();
        }
    }

    /** Opened by a crusher with the loot module. */
    static final String RICH = "Rich";
    private static final float RICH_CHANCE = 0.1F;

    final Rarity rarity;
    final boolean opened;

    public GeodeItem(Rarity rarity, boolean opened) {
        super(new Properties().stacksTo(opened ? 16 : 64));
        this.rarity = rarity;
        this.opened = opened;
    }

    /** What a cracker makes of it. */
    public Item opened() {
        return rarity.opened();
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(rarity.color);
    }

    private Block block() {
        return (switch (rarity) {
            case COMMON -> ModBlocks.COMMON_GEODE;
            case RARE -> ModBlocks.RARE_GEODE;
            case EPIC -> ModBlocks.EPIC_GEODE;
            case LEGENDARY -> ModBlocks.LEGENDARY_GEODE;
        }).get();
    }

    /** A geode that is still shut can be put down. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (opened) return InteractionResult.PASS;
        BlockPlaceContext place = new BlockPlaceContext(context);
        BlockState state = block().getStateForPlacement(place);
        Level level = place.getLevel();
        BlockPos pos = place.getClickedPos();
        if (state == null || !place.canPlace() || !state.canSurvive(level, pos) || !level.isUnobstructed(state, pos, CollisionContext.empty())) return InteractionResult.FAIL;
        Player player = place.getPlayer();
        if (!level.isClientSide) {
            level.setBlock(pos, state, Block.UPDATE_ALL_IMMEDIATE);
            level.playSound(null, pos, SoundEvents.TUFF_PLACE, SoundSource.BLOCKS, 1, 0.8F);
            level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
            if (player == null || !player.getAbilities().instabuild) place.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!opened) return InteractionResultHolder.pass(stack);
        level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F, 0.7F);
        if (!level.isClientSide) {
            GeodeEntity thrown = new GeodeEntity(level, player);
            thrown.setItem(stack);
            thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.2F, 1);
            level.addFreshEntity(thrown);
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** The geode breaks here like glass, and its prizes fall out. */
    void shatter(ServerLevel level, Vec3 at, ItemStack stack, @Nullable Entity thrower) {
        LootParams.Builder loot = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at).withOptionalParameter(LootContextParams.THIS_ENTITY, thrower);
        if (thrower instanceof Player player) loot.withLuck(player.getLuck());
        LootParams params = loot.create(LootContextParamSets.CHEST);
        for (int i = stack.hasTag() && stack.getTag().getBoolean(RICH) && level.random.nextFloat() < RICH_CHANCE ? 0 : 1; i < 2; i++) {
            level.getServer().getLootData().getLootTable(RepalamodMod.id("gameplay/geode_" + rarity.name().toLowerCase(Locale.ROOT))).getRandomItems(params).forEach(item -> Containers.dropItemStack(level, at.x, at.y, at.z, item));
        }
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1, 0.9F);
        level.playSound(null, at.x, at.y, at.z, rarity.sound(), SoundSource.PLAYERS, 0.8F, 1);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack), at.x, at.y, at.z, 24, 0.15D, 0.15D, 0.15D, 0.12D);
    }
}
