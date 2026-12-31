package net.mew.repalamod.content.boss;

import net.mew.repalamod.content.corruption.CorruptedLand;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Used on the ground, calls its guardian and breaks. */
public class BossKeyItem extends Item {
    private final BossKind kind;

    public BossKeyItem(Properties properties, BossKind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos().above();
        if (!Profiles.of(context.getLevel()).is(Toggle.BOSSES)) return refuse(player, "message.repalamod.disabled");
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) return InteractionResult.FAIL;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return refuse(player, "message.repalamod.boss.peaceful");
        if (kind == BossKind.VORAGOS && !CorruptedLand.is(level)) return refuse(player, "message.repalamod.boss.land");
        GuardianBossEntity boss = ModEntities.BOSSES.get(kind).get().create(level);
        if (boss == null) return InteractionResult.FAIL;
        boss.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, context.getRotation() + 180.0F, 0.0F);
        if (!level.noCollision(boss, boss.getBoundingBox().inflate(1.0D, 0.0D, 1.0D))) return refuse(player, "message.repalamod.boss.room");
        boss.rise();
        level.addFreshEntity(boss);
        if (player == null || !player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult refuse(@Nullable Player player, String message) {
        if (player != null) player.displayClientMessage(Component.translatable(message).withStyle(ChatFormatting.RED), true);
        return InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
