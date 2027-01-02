package net.mew.repalamod.content.alignment;

import com.mojang.authlib.GameProfile;
import net.mew.repalamod.content.OptionalContent;
import net.mew.repalamod.content.hub.Hub.Action;
import net.mew.repalamod.content.hub.Hub.Ask;
import net.mew.repalamod.content.hub.Hub.Page;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("repalamod")
@PrefixGameTestTemplate(false)
public class AlignmentTests {
    private static final int A = Alignments.AWAY, C = Alignments.CAMP;

    /** Centred on chunk 0, 0: the camp of the Order is at -20, the one of the Chaos at 20. */
    private static Alignments fresh() {
        Alignments all = new Alignments();
        all.place(new ChunkPos(0, 0));
        return all;
    }

    @GameTest(template = "empty", batch = "alignment")
    public static void landGrowsFromTheCamp(GameTestHelper helper) {
        Alignments all = fresh();
        check(all.camp(-A, 0) == Alignment.ORDER && all.camp(A + C, C) == Alignment.CHAOS && all.camp(0, 0) == null, "the camps are elsewhere");
        check(!all.mayTake(0, 0, Alignment.ORDER), "a chunk far from everything");
        check(!all.mayTake(A - C, 0, Alignment.ORDER) && !all.mayTake(-A, 0, Alignment.ORDER), "a camp can be taken");
        int edge = -A + C + 1;
        check(all.mayTake(edge, 0, Alignment.ORDER) && !all.mayTake(edge, 0, Alignment.CHAOS), "next to the camp");
        check(!all.mayTake(edge, C + 1, Alignment.ORDER), "by a corner");
        check(all.take(edge, 0, Alignment.ORDER) == 1 && all.owner(edge, 0) == Alignment.ORDER && all.mayTake(edge + 1, 0, Alignment.ORDER) && !all.mayTake(edge, 0, Alignment.ORDER), "one chunk further");
        check(all.leading() == Alignment.ORDER && all.held(Alignment.ORDER) == 1, "who leads");
        all.take(A - C - 1, 0, Alignment.CHAOS);
        check(all.leading() == null, "nobody leads when even");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "alignment")
    public static void whatIsClosedInFalls(GameTestHelper helper) {
        Alignments all = fresh();
        all.take(0, 0, Alignment.CHAOS);
        int won = 0;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.max(Math.abs(x), Math.abs(z)) == 2 && !(x == 2 && z == 0)) won += all.take(x, z, Alignment.ORDER);
        check(won == 15 && all.owner(0, 0) == Alignment.CHAOS, "the ring is still open");
        check(all.take(2, 0, Alignment.ORDER) == 10 && all.owner(0, 0) == Alignment.ORDER && all.held(Alignment.CHAOS) == 0 && all.held(Alignment.ORDER) == 25, "the enclave did not fall");
        // a ring around a camp wins the ring only
        all = fresh();
        won = 0;
        for (int x = -C - 1; x <= C + 1; x++) for (int z = -C - 1; z <= C + 1; z++) if (Math.max(Math.abs(x), Math.abs(z)) == C + 1) won += all.take(A + x, z, Alignment.ORDER);
        check(won == 8 * (C + 1) && all.owner(A, 0) == Alignment.CHAOS, "a camp fell");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "alignment")
    public static void aSideIsChosenAndSaved(GameTestHelper helper) {
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), new GameProfile(UUID.randomUUID(), "chooser"));
        Alignments all = fresh();
        check(all.answer(player, join(7)).delay() == 0, "a side that does not exist");
        check(all.answer(player, join(1)).delay() > 2 * 24 * 3600, "no delay after the choice");
        check(!all.answer(player, join(0)).message().getString().isEmpty(), "changed at once");
        all.take(5, 5, Alignment.CHAOS);
        all = Alignments.load(all.save(new CompoundTag()));
        var view = all.answer(player, new Ask(Page.ALIGNMENT, Action.SHOW, "", 0, 0));
        check(view.delay() > 0 && view.held()[1] == 1 && view.held()[0] == 0 && all.owner(5, 5) == Alignment.CHAOS && all.camp(A, 0) == Alignment.CHAOS, "not saved: " + view);
        FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        view.write(buffer);
        var read = new Alignments.View(buffer);
        check(read.side() == view.side() && read.delay() == view.delay() && read.camps()[2] == view.camps()[2] && read.land().length == Alignments.MAP * Alignments.MAP && buffer.readableBytes() == 0, "the page is not what was sent");
        helper.succeed();
    }

    /** Far from the other tests, and taken away by nobody: the world of the tests is thrown away. */
    @GameTest(template = "empty", batch = "alignment", timeoutTicks = 400)
    public static void campsStand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (Alignment side : Alignment.values()) {
            BlockPos middle = new ChunkPos(200 + 10 * side.ordinal(), 200).getMiddleBlockPosition(0);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.getChunk(200 + 10 * side.ordinal() + x, 200 + z);
            BlockPos nexus = middle.atY(Camps.build(level, side, middle) + 1);
            check(level.getBlockState(nexus).is((side == Alignment.ORDER ? ModBlocks.ORDER_NEXUS : ModBlocks.CHAOS_NEXUS).get()), side + " has no nexus");
            check(level.getBlockState(nexus).getDestroySpeed(level, nexus) < 0, "a nexus breaks");
            check(level.getBlockState(nexus.offset(0, 0, 7)).isAir() && level.getBlockState(nexus.offset(0, 1, 7)).isAir() && !level.getBlockState(nexus.offset(0, -1, 7)).isAir(), "nowhere to arrive");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "alignment")
    public static void everythingHidesWithTheSetting(GameTestHelper helper) {
        for (var item : new net.minecraft.world.level.ItemLike[] {ModItems.ORDER_HELMET.get(), ModItems.CHAOS_BOOTS.get(), ModItems.ORDER_NEXUS_SHARD.get(), ModItems.ORDER_VS_CHAOS_BOOK.get(), ModBlocks.CHAOS_NEXUS.get(), ModBlocks.ORDER_BANNER.get()})
            check(!OptionalContent.allows(net.mew.repalamod.profile.Preset.V9.draft().build(), item) && OptionalContent.allows(net.mew.repalamod.profile.Preset.V10.draft().build(), item), item + " does not follow the setting");
        helper.succeed();
    }

    private static Ask join(long side) {
        return new Ask(Page.ALIGNMENT, Action.JOIN, "", side, 0);
    }

    private static void check(boolean good, String message) {
        if (!good) throw new GameTestAssertException(message);
    }
}
