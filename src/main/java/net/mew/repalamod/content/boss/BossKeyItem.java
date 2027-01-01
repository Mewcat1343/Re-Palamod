package net.mew.repalamod.content.boss;

import net.mew.repalamod.content.corruption.Corruption;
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
import net.minecraft.world.item.context.UseOnContext;

import org.jetbrains.annotations.Nullable;

/** Pays for the dungeon of its guardian, at a gate. */
public class BossKeyItem extends Item {
    public BossKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null) context.getPlayer().displayClientMessage(Component.translatable("message.repalamod.boss.gate").withStyle(ChatFormatting.RED), true);
        return InteractionResult.FAIL;
    }
}
