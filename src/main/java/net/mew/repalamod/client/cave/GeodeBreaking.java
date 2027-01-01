package net.mew.repalamod.client.cave;

import net.mew.repalamod.content.cave.GeodeItem;
import net.mew.repalamod.content.cave.GeodeMachineEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** As on Paladium: the pistons come and stay stuck to the geode, it cracks blow by blow and its shards fall, then they go back fast. */
final class GeodeBreaking {
    /** When the pistons touch the geode, on a scale from 0 to 1. They let it go at {@link GeodeMachineEntity#OPENED}. */
    private static final float TOUCH = 0.2F;
    private static final int SHAKE = 4, LIFE = 22;
    /** The pixels that each blow darkens, two numbers each. */
    private static final int[][] CRACKS = {
            {7, 7, 8, 8, 8, 9}, {7, 6, 6, 5, 9, 10, 9, 11}, {5, 8, 6, 8, 4, 9, 10, 7, 11, 6}, {6, 4, 7, 3, 10, 12, 7, 10, 6, 11, 5, 12}, {12, 6, 3, 10, 9, 5, 10, 4, 11, 9, 12, 10, 8, 12}};

    private static final class Shard {
        private float x, y, oldX, oldY, speedX, speedY;
        private int age;
        private final int u, v, size;

        private Shard(RandomSource random) {
            x = oldX = (random.nextFloat() - 0.5F) * 10;
            y = oldY = (random.nextFloat() - 0.5F) * 8;
            speedX = (random.nextFloat() - 0.5F) * 2.4F;
            speedY = -0.6F - random.nextFloat() * 1.2F;
            size = 2 + random.nextInt(2);
            u = 3 + random.nextInt(8);
            v = 3 + random.nextInt(8);
        }

        private boolean fall() {
            oldX = x;
            oldY = y;
            x += speedX;
            y += speedY += 0.32F;
            return ++age > LIFE;
        }
    }

    private final RandomSource random = RandomSource.create();
    private final List<Shard> shards = new ArrayList<>();
    private ItemStack broken = ItemStack.EMPTY;
    private float last, now;
    private int shake;

    /** {@code progress} from 0 to 1, or less than 0 at rest. */
    void tick(float progress, ItemStack geode) {
        last = progress < now ? 0 : now;
        now = Math.max(0, progress);
        if (now < last) last = now;
        if (shake > 0) shake--;
        shards.removeIf(Shard::fall);
        if (geode.isEmpty() || GeodeMachineEntity.blows(now) <= GeodeMachineEntity.blows(last)) return;
        shake = SHAKE;
        broken = geode.copy();
        for (int i = 0; i < 8; i++) shards.add(new Shard(random));
    }

    /** How far the pistons are, from 0 when open to 1 when they hold the geode. */
    float closed(float partialTick) {
        float at = Mth.lerp(partialTick, last, now);
        if (at < TOUCH) return Mth.square(at / TOUCH);
        if (at < GeodeMachineEntity.OPENED) return 1;
        return Mth.square(1 - Math.min(1, (at - GeodeMachineEntity.OPENED) / (1 - GeodeMachineEntity.OPENED)));
    }

    /** What trembles at each blow. */
    int shake() {
        return shake == 0 ? 0 : shake % 2 == 0 ? 1 : -1;
    }

    /** The geode with its cracks, then the two halves of it, then what falls from it. {@code x} and {@code y} are its middle. */
    void render(GuiGraphics g, ItemStack geode, int x, int y, float partialTick) {
        boolean open = now >= GeodeMachineEntity.OPENED && geode.getItem() instanceof GeodeItem;
        int left = x - 8 + shake(), top = y - 8;
        if (!geode.isEmpty()) g.renderItem(open ? new ItemStack(((GeodeItem) geode.getItem()).opened()) : geode, left, top);
        g.pose().pushPose();
        // in front of the items
        g.pose().translate(0, 0, 250);
        if (!geode.isEmpty() && !open) for (int i = 0; i < GeodeMachineEntity.blows(now); i++) for (int j = 0; j < CRACKS[i].length; j += 2) {
            g.fill(left + CRACKS[i][j], top + CRACKS[i][j + 1], left + CRACKS[i][j] + 1, top + CRACKS[i][j + 1] + 1, 0xE0140C18);
        }
        if (!shards.isEmpty()) {
            TextureAtlasSprite sprite = Minecraft.getInstance().getItemRenderer().getModel(broken, null, null, 0).getParticleIcon();
            int width = Math.round(sprite.contents().width() / (sprite.getU1() - sprite.getU0())), height = Math.round(sprite.contents().height() / (sprite.getV1() - sprite.getV0()));
            for (Shard shard : shards) {
                g.pose().pushPose();
                g.pose().translate(x + Mth.lerp(partialTick, shard.oldX, shard.x), y + Mth.lerp(partialTick, shard.oldY, shard.y), 0);
                g.blit(sprite.atlasLocation(), 0, 0, 0, sprite.getX() + shard.u, sprite.getY() + shard.v, shard.size, shard.size, width, height);
                g.pose().popPose();
            }
        }
        g.pose().popPose();
    }
}
