package net.mew.repalamod.content.wither;

import net.mew.repalamod.content.Details;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Calls a Wither, once in a {@link WitherReceptacleBlock}. */
public class WitherGemItem extends Item {
    private final WitherKind kind;

    public WitherGemItem(Properties properties, WitherKind kind) {
        super(properties);
        this.kind = kind;
    }

    public WitherKind kind() {
        return kind;
    }

    /** Only a receptacle can wake it up. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) return InteractionResult.PASS;
        if (!context.getLevel().isClientSide) context.getPlayer().displayClientMessage(Component.translatable("message.repalamod.receptacle.needed").withStyle(ChatFormatting.RED), true);
        return InteractionResult.FAIL;
    }

    @Nullable
    public static WitherBoss summon(ServerLevel level, BlockPos pos, WitherKind kind) {
        return EntityType.WITHER.spawn(level, null, wither -> {
            kind.mark(wither);
            wither.getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind.health);
            if (kind != WitherKind.NORMAL) wither.setCustomName(Component.translatable(kind.translationKey()));
            wither.makeInvulnerable();
        }, pos, MobSpawnType.MOB_SUMMONED, false, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Details.line(kind.translationKey() + ".help"));
        lines.add(Details.line("tooltip.repalamod.wither_gem", kind.seconds < 60 ? kind.seconds + " s" : kind.seconds / 60 + " min"));
    }
}
