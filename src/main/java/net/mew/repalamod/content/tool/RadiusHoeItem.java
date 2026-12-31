package net.mew.repalamod.content.tool;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class RadiusHoeItem extends HoeItem {
    private final int areaSize;

    public RadiusHoeItem(Tier tier, int attackDamage, float attackSpeed, Properties properties, int areaSize) {
        super(tier, attackDamage, attackSpeed, properties);
        this.areaSize = areaSize;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP) return InteractionResult.PASS;

        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);

        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        BlockPos center = context.getClickedPos();
        Vec3 hit = context.getClickLocation();

        int startX = -(areaSize / 2);
        int startZ = -(areaSize / 2);
        if (areaSize % 2 == 0) {
            if (hit.x - center.getX() >= 0.5D) startX++;
            if (hit.z - center.getZ() >= 0.5D) startZ++;
        }

        ItemStack original = context.getItemInHand();
        ItemStack simulated = original.copy();
        boolean tilled = false;

        for (int x = startX; x < startX + areaSize; x++) {
            for (int z = startZ; z < startZ + areaSize; z++) {
                BlockPos target = center.offset(x, 0, z);
                simulated.setDamageValue(0);
                BlockHitResult hitResult = new BlockHitResult(Vec3.atCenterOf(target), Direction.UP, target, false);
                UseOnContext targetContext = new UseOnContext(level, player, context.getHand(), simulated, hitResult);
                if (super.useOn(targetContext).consumesAction()) tilled = true;
            }
        }

        if (!tilled) return InteractionResult.PASS;

        original.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(context.getHand()));
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSoundPacket(
                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.HOE_TILL), SoundSource.BLOCKS,
                    center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D,
                    1.0F, 1.0F, level.random.nextLong()));
        }
        return InteractionResult.sidedSuccess(false);
    }
}
