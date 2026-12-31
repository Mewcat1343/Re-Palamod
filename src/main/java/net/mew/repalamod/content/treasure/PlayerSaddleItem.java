package net.mew.repalamod.content.treasure;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Rides another player, who agrees by sneaking. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public class PlayerSaddleItem extends Item {
    public PlayerSaddleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player rider, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player mount) || !Profiles.of(rider.level()).is(Toggle.GADGETS)) return InteractionResult.PASS;
        if (rider.level().isClientSide) return InteractionResult.SUCCESS;
        if (!mount.isShiftKeyDown() || mount.isVehicle() || rider.isVehicle() || rider.isPassenger()) {
            rider.displayClientMessage(Component.translatable("message.repalamod.saddle.refused", mount.getDisplayName()), true);
            return InteractionResult.FAIL;
        }
        rider.startRiding(mount, true);
        return InteractionResult.CONSUME;
    }

    /** The game tells everyone who rides a player, except the player ridden. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMount(EntityMountEvent event) {
        if (!(event.getEntityBeingMounted() instanceof ServerPlayer mount)) return;
        // once the ride has begun or ended
        mount.server.tell(new net.minecraft.server.TickTask(mount.server.getTickCount(), () -> mount.connection.send(new ClientboundSetPassengersPacket(mount))));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
    }
}
