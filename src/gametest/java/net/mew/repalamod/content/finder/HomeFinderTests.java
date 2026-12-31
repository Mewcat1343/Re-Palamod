package net.mew.repalamod.content.finder;

import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.Connection;
import io.netty.channel.embedded.EmbeddedChannel;
import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.faction.Faction.Claim;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class HomeFinderTests {
    private static final BlockPos CENTER = new BlockPos(4, 1, 4);

    @GameTest(template = "empty", batch = "homes")
    public static void aShieldHidesTheHome(GameTestHelper helper) {
        var level = helper.getLevel();
        Factions factions = Factions.of(level.getServer());
        ServerPlayer owner = player(helper), seeker = join(helper, "seeker");
        BlockPos home = helper.absolutePos(CENTER), from = home.offset(300, 0, -300);
        check(factions.create(owner, "Home" + owner.getRandom().nextInt(100_000)).ok(), "no faction");
        try {
            check(factions.claim(owner, Claim.of(level, home)).ok() && factions.setHome(owner).ok(), "no home");
            BlockPos found = HomeFinderBlock.search(level, from, seeker);
            check(found != null && found.closerThan(home, 3), "found " + found);
            check(HomeFinderBlock.direction(from, found).equals("sw"), "direction " + HomeFinderBlock.direction(from, found));
            check(HomeFinderBlock.search(level, from, owner) == null, "finds one's own home");
            BlockPos finder = helper.absolutePos(CENTER.offset(-2, 0, 0));
            level.setBlockAndUpdate(finder, ModBlocks.HOME_FINDER.get().defaultBlockState());
            click(level, finder, seeker, false);
            check(level.getBlockState(finder).getValue(HomeFinderBlock.MODE) == HomeFinderBlock.Mode.SEARCHING, "no search");
            for (int i = 0; i < 2; i++) click(level, finder, seeker, true);
            check(level.getBlockState(finder).getValue(HomeFinderBlock.MODE) == HomeFinderBlock.Mode.SEARCHING, "its rest can be cut short");
            level.setBlockAndUpdate(finder, ModBlocks.HOME_FINDER.get().defaultBlockState());
            click(level, finder, seeker, false);
            check(level.getBlockState(finder).getValue(HomeFinderBlock.MODE) == HomeFinderBlock.Mode.OFF, "a new block does not wait");
            level.removeBlock(finder, false);
            helper.setBlock(CENTER.offset(2, 0, 0), ModBlocks.HOME_FINDER.get().defaultBlockState().setValue(HomeFinderBlock.MODE, HomeFinderBlock.Mode.PROTECTION));
            check(HomeFinderBlock.search(level, from, seeker) == null, "the shield hides nothing");
            helper.destroyBlock(CENTER.offset(2, 0, 0));
            check(HomeFinderBlock.search(level, from, seeker) != null, "a broken shield still hides");
        } finally {
            factions.disband(owner);
            level.getServer().getPlayerList().remove(seeker);
        }
        helper.succeed();
    }

    private static void click(net.minecraft.server.level.ServerLevel level, BlockPos pos, ServerPlayer player, boolean sneaking) {
        player.setShiftKeyDown(sneaking);
        level.getBlockState(pos).use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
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

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "p" + helper.getLevel().random.nextInt(1_000_000)));
        BlockPos at = helper.absolutePos(CENTER);
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        return player;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
