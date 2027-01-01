package net.mew.repalamod.content.tool;

import java.util.function.IntSupplier;
import net.mew.repalamod.content.legendary.GodPickaxeItem;
import net.mew.repalamod.material.RecentStats;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "repalamod")
public final class HammerMiningZone {
    private static final int MAX_SOUNDS = 8;
    private static boolean breaking;

    private HammerMiningZone() {}

    /** Whether a tool of the mod is breaking the blocks around the one that was hit. */
    public static boolean isBreaking() {
        return breaking;
    }

    /** Breaks without the hammer of the player, who only guides something else. */
    public static int alone(IntSupplier work) {
        boolean before = breaking;
        breaking = true;
        try {
            return work.getAsInt();
        } finally {
            breaking = before;
        }
    }

    /** Lowest priority: when a claim mod cancels the first block, the zone must not break either. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (breaking || !(event.getPlayer() instanceof ServerPlayer player) || player.isShiftKeyDown()) return;
        if (!Profiles.server().is(Toggle.HAMMER_AREA)) return;

        ItemStack tool = player.getMainHandItem();
        boolean hammer = tool.is(ModTags.HAMMERS) || tool.is(ModItems.ENDIUM_PICKAXE.get()) && RecentStats.on()
                || GodPickaxeItem.has(tool, GodPickaxeItem.Upgrade.WIDE);
        if (!hammer && !tool.is(ModTags.EXCAVATORS)) return;

        TagKey<Block> mineable = hammer ? BlockTags.MINEABLE_WITH_PICKAXE : BlockTags.MINEABLE_WITH_SHOVEL;
        if (!event.getState().is(mineable)) return;

        ServerLevel level = player.serverLevel();
        BlockPos origin = event.getPos();
        BlockHitResult hit = level.clip(new ClipContext(player.getEyePosition(), Vec3.atCenterOf(origin),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        // the middle of a block mined by its edge may be hidden: the look then gives the side
        boolean seen = hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(origin);
        Vec3 look = player.getLookAngle();
        Direction face = seen ? hit.getDirection() : Direction.getNearest(look.x, look.y, look.z).getOpposite();
        Direction inward = face.getOpposite();
        Direction a = face.getAxis() == Direction.Axis.X ? Direction.UP : Direction.EAST;
        Direction b = face.getAxis() == Direction.Axis.Z ? Direction.UP : Direction.SOUTH;
        int depth = tool.is(ModTags.DEEP_HAMMERS) ? 3 : 1;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int sounds = 0;

        breaking = true;
        try {
            for (int d = 0; d < depth; d++) {
                for (int i = -1; i <= 1; i++) {
                    for (int j = -1; j <= 1; j++) {
                        if (d == 0 && i == 0 && j == 0) continue;
                        if (tool.isEmpty()) return;
                        cursor.set(origin).move(inward, d).move(a, i).move(b, j);
                        BlockState state = level.getBlockState(cursor);
                        if (!state.is(mineable) || state.hasBlockEntity()
                                || state.getDestroySpeed(level, cursor) < 0
                                || !tool.isCorrectToolForDrops(state)) continue;
                        BlockPos target = cursor.immutable();
                        if (player.gameMode.destroyBlock(target) && sounds++ < MAX_SOUNDS) {
                            player.connection.send(new ClientboundLevelEventPacket(2001, target, Block.getId(state), false));
                        }
                    }
                }
            }
        } finally {
            breaking = false;
        }
    }
}
