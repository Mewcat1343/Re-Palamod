package net.mew.repalamod.content.golem;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.milestone.Milestones;
import net.mew.repalamod.registry.ModEntities;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/** Birth of the golems, what their windows ask for, and the command that fills their list of friends. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Golems {
    public enum Action { PROFILE, STORAGE, LEARN, CHOOSE, RENAME }

    public record Ask(Action action, int golem, int what, int answer, String text) {
        public Ask(FriendlyByteBuf buffer) {
            this(buffer.readEnum(Action.class), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(64));
        }

        public void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(action).writeVarInt(golem).writeVarInt(what).writeVarInt(answer).writeUtf(text, 64);
        }

        public void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player != null) serve(player, this);
            });
            context.get().setPacketHandled(true);
        }
    }

    private Golems() {}

    public static void registerPacket() {
        RepalamodMod.addNetworkMessage(Ask.class, Ask::write, Ask::new, Ask::handle);
    }

    static InteractionResult say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
        return InteractionResult.CONSUME;
    }

    // --- Birth ------------------------------------------------------------------------------------------------------

    /** One golem by chunk, more when all of them are peaceful and know how to share it. */
    public static boolean hasRoom(ServerLevel level, BlockPos pos, GolemSheet sheet) {
        ChunkPos chunk = new ChunkPos(pos);
        List<GolemEntity> there = level.getEntitiesOfClass(GolemEntity.class, new AABB(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX() + 1, level.getMaxBuildHeight(), chunk.getMaxBlockZ() + 1),
                golem -> golem.isAlive() && golem.chunkPosition().equals(chunk));
        int most = sheet.crowd();
        for (GolemEntity golem : there) most = Math.min(most, golem.sheet().crowd());
        return there.size() < most;
    }

    /** @param careful refuses a place too narrow for it, where it would suffocate */
    @Nullable
    public static GolemEntity raise(ServerLevel level, BlockPos pos, GolemSheet sheet, ServerPlayer owner, boolean careful) {
        GolemEntity golem = ModEntities.GUARDIAN_GOLEM.get().create(level);
        if (golem == null) return null;
        golem.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, owner.getYRot() + 180, 0);
        if (careful && !level.noCollision(golem)) return null;
        sheet.owner = owner.getUUID();
        sheet.ownerName = owner.getGameProfile().getName();
        golem.wake(sheet);
        level.addFreshEntity(golem);
        level.playSound(null, golem, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.NEUTRAL, 1.5F, 0.6F);
        Milestones.reach(owner, "golem");
        return golem;
    }

    // --- Windows ----------------------------------------------------------------------------------------------------

    static void open(ServerPlayer player, GolemEntity golem, boolean storage) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, opener) -> new GolemMenu(id, inventory, golem, storage), golem.getDisplayName()),
                buffer -> buffer.writeVarInt(golem.getId()).writeBoolean(storage));
    }

    static void serve(ServerPlayer player, Ask ask) {
        if (ask.action == Action.RENAME) {
            if (player.getMainHandItem().getItem() instanceof GolemItems.Renamer) GolemItems.setName(player.getMainHandItem(), ask.text);
            return;
        }
        if (!(player.level().getEntity(ask.golem) instanceof GolemEntity golem) || !golem.isAlive() || golem.distanceToSqr(player) > 100 || !golem.mayManage(player)) return;
        switch (ask.action) {
            case PROFILE -> open(player, golem, false);
            case STORAGE -> {
                if (golem.sheet().has(GolemSkill.STORAGE)) open(player, golem, true);
            }
            case LEARN -> {
                if (ask.what < 0 || ask.what >= GolemSkill.VALUES.length || !golem.sheet().learn(GolemSkill.VALUES[ask.what])) return;
                golem.changed();
                golem.level().playSound(null, golem, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6F, 1.4F);
            }
            case CHOOSE -> {
                if (ask.what < 0 || ask.what >= GolemChoice.VALUES.length || !golem.sheet().has(GolemChoice.VALUES[ask.what].skill)) return;
                golem.sheet().choose(GolemChoice.VALUES[ask.what], ask.answer);
                golem.changed();
            }
            default -> {}
        }
    }

    // --- Withers ----------------------------------------------------------------------------------------------------

    /** A wither hunter may have peace instead. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.boss.wither.WitherBoss && event.getNewTarget() instanceof GolemEntity golem && golem.sheet().chose(GolemChoice.WITHER, 2)) event.setCanceled(true);
    }

    // --- Command ----------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("whitelistgolem")
                .then(Commands.literal("add").then(Commands.argument("player", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(context.getSource().getOnlinePlayerNames(), builder)).executes(context -> list(context, true))))
                .then(Commands.literal("remove").then(Commands.argument("player", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(GolemItems.names(context.getSource().getPlayerOrException().getMainHandItem()), builder)).executes(context -> list(context, false)))));
    }

    private static int list(CommandContext<CommandSourceStack> context, boolean add) throws CommandSyntaxException {
        ItemStack whitelist = context.getSource().getPlayerOrException().getMainHandItem();
        String name = StringArgumentType.getString(context, "player");
        String problem = null;
        List<String> names = GolemItems.names(whitelist);
        if (!whitelist.is(ModItems.GUARDIAN_WHITELIST.get())) problem = "golem.repalamod.list.hand";
        else if (add && (name.length() > 16 || names.size() >= GolemItems.MAX_PLAYERS)) problem = "golem.repalamod.list.full";
        else if (add == names.stream().anyMatch(name::equalsIgnoreCase)) problem = add ? "golem.repalamod.list.already" : "golem.repalamod.list.unknown";
        if (problem != null) {
            context.getSource().sendFailure(Component.translatable(problem, name));
            return 0;
        }
        if (add) names.add(name);
        else names.removeIf(name::equalsIgnoreCase);
        GolemItems.setNames(whitelist, names);
        context.getSource().sendSuccess(() -> Component.translatable(add ? "golem.repalamod.list.added" : "golem.repalamod.list.removed", name), false);
        return 1;
    }
}
