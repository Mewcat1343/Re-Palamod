package net.mew.repalamod.content.finder;

import net.mew.repalamod.content.travel.Homes;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.Connection;
import io.netty.channel.embedded.EmbeddedChannel;
import com.mojang.authlib.GameProfile;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class HomeFinderTests {
    private static final BlockPos CENTER = new BlockPos(4, 1, 4);

    /** Built, fed with findium, it shows the home of someone else; its guard, once woken and beaten, takes the home away. */
    @GameTest(template = "empty", batch = "homes", timeoutTicks = 200)
    public static void theGuardKeepsTheHome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer seeker = join(helper, "seeker"), owner = join(helper, "owner");
        BlockPos finder = helper.absolutePos(CENTER.above(4)), home = helper.absolutePos(CENTER.offset(3, 0, 0));
        for (ServerPlayer player : new ServerPlayer[] {seeker, owner}) player.teleportTo(level, home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0, 0);
        CompoundTag homes = new CompoundTag();
        homes.put("mine", GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, GlobalPos.of(level.dimension(), home)).result().orElseThrow());
        Homes.of(level.getServer()).set(owner, homes);

        level.setBlockAndUpdate(finder, ModBlocks.HOME_FINDER.get().defaultBlockState());
        check(HomeFinderBlock.floors(level, finder) == 0, "no quartz yet");
        for (BlockPos pos : BlockPos.betweenClosed(finder.offset(-1, -1, -1), finder.offset(1, -1, 1))) level.setBlockAndUpdate(pos, ModBlocks.EMPOWERED_QUARTZ.get().defaultBlockState());
        check(HomeFinderBlock.floors(level, finder) == 1 && HomeFinderBlock.radius(1) == 8 && HomeFinderBlock.radius(5) == 128, "floors " + HomeFinderBlock.floors(level, finder));
        HomeFinderEntity entity = (HomeFinderEntity) level.getBlockEntity(finder);
        seeker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TITANE_FASTSWORD.get()));
        click(level, finder, seeker, false);
        check(seeker.getMainHandItem().isEmpty() && level.getBlockState(finder).getValue(HomeFinderBlock.MODE) == HomeFinderBlock.Mode.SEARCHING, "not built");
        drop(level, finder, 20);
        helper.runAfterDelay(25, () -> {
            check(entity.guards().size() == 1, "guards " + entity.guards().size());
            HomeGuardEntity guard = entity.guards().get(0);
            check(guard.player().equals("owner") && guard.blockPosition().equals(home), "guard of " + guard.player());
            check(!guard.hurt(seeker.damageSources().playerAttack(seeker), 10), "a ghost is hurt");
            seeker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HOUSING_STONE.get()));
            guard.interact(seeker, InteractionHand.MAIN_HAND);
            check(guard.isAwake() && !Homes.of(level.getServer()).around(level, finder, 8, seeker.getUUID()).isEmpty(), "asleep");
            guard.hurt(seeker.damageSources().playerAttack(seeker), 1000);
            check(guard.isDeadOrDying() && Homes.of(level.getServer()).around(level, finder, 8, seeker.getUUID()).isEmpty(), "the home is still there");
            end(helper, finder, seeker, owner);
        });
    }

    /** Locked, with findium in a hopper above, it keeps the others from settling or sleeping there. */
    @GameTest(template = "empty", batch = "homes2", timeoutTicks = 200)
    public static void aProtectedLandRefusesHomes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer keeper = join(helper, "keeper"), other = join(helper, "other");
        BlockPos finder = helper.absolutePos(CENTER.above(4)), near = helper.absolutePos(CENTER.offset(3, 0, 0));
        for (ServerPlayer player : new ServerPlayer[] {keeper, other}) player.teleportTo(level, near.getX() + 0.5, near.getY(), near.getZ() + 0.5, 0, 0);
        for (BlockPos pos : BlockPos.betweenClosed(finder.offset(-1, -1, -1), finder.offset(1, -1, 1))) level.setBlockAndUpdate(pos, ModBlocks.EMPOWERED_QUARTZ.get().defaultBlockState());
        level.setBlockAndUpdate(finder, ModBlocks.HOME_FINDER.get().defaultBlockState());
        level.setBlockAndUpdate(finder.above(), Blocks.HOPPER.defaultBlockState());
        ((HopperBlockEntity) level.getBlockEntity(finder.above())).setItem(0, new ItemStack(ModItems.FINDIUM.get(), 2));
        keeper.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TITANE_FASTSWORD.get()));
        click(level, finder, keeper, false);
        click(level, finder, keeper, true);
        HomeShields shields = HomeShields.of(level);
        helper.runAfterDelay(25, () -> {
            check(level.getBlockState(finder).getValue(HomeFinderBlock.MODE) == HomeFinderBlock.Mode.PROTECTION, "not protected");
            check(((HopperBlockEntity) level.getBlockEntity(finder.above())).getItem(0).getCount() == 1, "burnt more than one");
            check(shields.refuses(other) && !shields.refuses(keeper), "refuses the wrong one");
            level.getServer().getPlayerList().remove(other);
            check(Homes.of(level.getServer()).around(level, finder, 8, keeper.getUUID()).isEmpty(), "sleeps on a protected land");
            level.removeBlock(finder.above(), false);
            end(helper, finder, keeper, null);
            check(!shields.refuses(other), "a broken one still protects");
        });
    }

    private static void end(GameTestHelper helper, BlockPos finder, ServerPlayer one, ServerPlayer two) {
        for (BlockPos pos : BlockPos.betweenClosed(finder.offset(-1, -1, -1), finder.offset(1, 0, 1))) helper.getLevel().removeBlock(pos, false);
        helper.killAllEntities();
        one.server.getPlayerList().remove(one);
        if (two != null) two.server.getPlayerList().remove(two);
        helper.succeed();
    }

    private static void drop(ServerLevel level, BlockPos finder, int count) {
        ItemEntity item = new ItemEntity(level, finder.getX() + 0.5, finder.getY() + 1.1, finder.getZ() + 0.5, new ItemStack(ModItems.FINDIUM.get(), count), 0, 0, 0);
        level.addFreshEntity(item);
    }

    private static void click(ServerLevel level, BlockPos pos, ServerPlayer player, boolean sneaking) {
        player.setShiftKeyDown(sneaking);
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
    }

    private static ServerPlayer join(GameTestHelper helper, String name) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), name)) {
            @Override
            public boolean isCreative() {
                return false;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        player.server.getPlayerList().placeNewPlayer(connection, player);
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
