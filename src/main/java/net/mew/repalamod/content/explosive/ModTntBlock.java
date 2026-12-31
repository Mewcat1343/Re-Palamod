package net.mew.repalamod.content.explosive;

import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/** Lit like vanilla TNT, but the explosion depends on its {@link Kind}. */
public class ModTntBlock extends TntBlock {
    public enum Kind {
        /** Pushes and hurts, but leaves the blocks alone. */
        KAWAII(3, 80), LESS_KAWAII(5, 60), BIG(8, 100),
        /** Soaks up water instead of exploding. */
        SPONGE(0, 40),
        /** Also withers whoever stands nearby. */
        WITHER(5, 80), ENDIUM(12, 120);

        final float power;
        final int fuse;

        Kind(float power, int fuse) {
            this.power = power;
            this.fuse = fuse;
        }
    }

    private final Kind kind;

    public ModTntBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public void onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction face, @Nullable LivingEntity igniter) {
        if (level.isClientSide) return;
        // The caller removes the block right after: give it back when nothing will explode.
        if (!enabled()) {
            popResource(level, pos, new ItemStack(this));
            return;
        }
        light(level, pos, igniter, kind.fuse);
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (!level.isClientSide && enabled()) {
            light(level, pos, explosion.getIndirectSourceEntity(), level.random.nextInt(kind.fuse / 4) + kind.fuse / 8);
        }
    }

    private void light(Level level, BlockPos pos, @Nullable LivingEntity igniter, int fuse) {
        level.addFreshEntity(new ModTntEntity(level, pos, defaultBlockState(), igniter, fuse));
    }

    private boolean enabled() {
        return Profiles.server().is(Toggle.SPECIAL_TNT) && (kind != Kind.ENDIUM || Profiles.server().is(Toggle.ENDIUM_DYNAMITE));
    }
}
