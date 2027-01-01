package net.mew.repalamod.content.cave;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** What the deep strata do to those who come without their gear, and what that gear uses up. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class CaveHazards {
    /** Seconds in the bad air before it hurts. */
    private static final int GRACE = 6;
    private static final float DAMAGE = 3;
    private static final String EXPOSED = "repalamodCaveExposed";
    private static final UUID STEP = UUID.fromString("5c1f8c0e-6d0a-4c8e-9a43-0d1d3a4c7b21");

    private CaveHazards() {}

    @Nullable
    public static Stratum around(Player player) {
        return Stratum.of(player.level().getBiome(BlockPos.containing(player.getEyePosition())));
    }

    /** Whether every piece is worn. */
    public static boolean equipped(Player player, Stratum stratum) {
        List<RegistryObject<Item>> gear = stratum.gear();
        for (int i = 0; i < gear.size(); i++) if (!player.getItemBySlot(EquipmentSlot.byTypeAndIndex(EquipmentSlot.Type.ARMOR, 3 - i)).is(gear.get(i).get())) return false;
        return true;
    }

    private static boolean spend(Player player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(item)) continue;
            stack.shrink(1);
            return true;
        }
        return false;
    }

    /** One more second of protection, if the gear and its supplies allow it. */
    static boolean breathe(Player player, Stratum stratum) {
        if (!equipped(player, stratum)) return false;
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        int left = CaveArmorItem.charge(head);
        if (left <= 0) {
            if (!spend(player, stratum.supply())) return false;
            left = CaveArmorItem.CHARGE;
        }
        CaveArmorItem.charge(head, left - 1);
        if (left == 31) player.displayClientMessage(Component.translatable("cave.repalamod.low", stratum.supply().getDescription()).withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        Stratum stratum = around(player);
        bonuses(player, stratum);
        if (stratum == null || stratum.gear().isEmpty() || !player.gameMode.isSurvival() || !Profiles.server().is(Toggle.CAVE_HAZARDS)) {
            player.getPersistentData().remove(EXPOSED);
            return;
        }
        second(player, stratum);
    }

    static void second(ServerPlayer player, Stratum stratum) {
        if (breathe(player, stratum)) {
            player.getPersistentData().remove(EXPOSED);
            if (stratum == Stratum.AQUATIC) {
                give(player, MobEffects.WATER_BREATHING, 60, 0);
                give(player, MobEffects.NIGHT_VISION, 260, 0);
            }
            if (stratum == Stratum.VOLCANIC) give(player, MobEffects.FIRE_RESISTANCE, 60, 0);
            return;
        }
        int exposed = player.getPersistentData().getInt(EXPOSED) + 1;
        player.getPersistentData().putInt(EXPOSED, exposed);
        player.displayClientMessage(Component.translatable("cave.repalamod.danger." + stratum.id()).withStyle(ChatFormatting.RED), true);
        if (exposed <= GRACE) return;
        player.hurt(source(player, stratum), DAMAGE);
        if (stratum == Stratum.TOXIC) give(player, MobEffects.CONFUSION, 120, 0);
        if (stratum == Stratum.AQUATIC) give(player, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
        if (stratum == Stratum.VOLCANIC) player.setSecondsOnFire(3);
    }

    private static DamageSource source(ServerPlayer player, Stratum stratum) {
        ResourceKey<DamageType> type = ResourceKey.create(Registries.DAMAGE_TYPE, RepalamodMod.id("cave_" + stratum.id()));
        return new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type));
    }

    private static void give(ServerPlayer player, MobEffect effect, int ticks, int level) {
        player.addEffect(new MobEffectInstance(effect, ticks, level, true, false));
    }

    /** The suits help to move, in the caves only: jump of the chestplates, speed of the leggings, step of the boots. */
    private static void bonuses(ServerPlayer player, @Nullable Stratum stratum) {
        if (stratum != null) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST), legs = player.getItemBySlot(EquipmentSlot.LEGS);
            if (chest.is(ModItems.DIVING_CHESTPLATE.get()) || chest.is(ModItems.THERMAL_CHESTPLATE.get())) give(player, MobEffects.JUMP, 60, 2);
            if (legs.is(ModItems.DIVING_LEGGINGS.get()) || legs.is(ModItems.THERMAL_LEGGINGS.get())) give(player, MobEffects.MOVEMENT_SPEED, 60, 2);
        }
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        boolean steps = stratum != null && (boots.is(ModItems.DIVING_BOOTS.get()) || boots.is(ModItems.THERMAL_BOOTS.get()));
        AttributeInstance step = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (step == null || steps == (step.getModifier(STEP) != null)) return;
        if (steps) step.addTransientModifier(new AttributeModifier(STEP, "Boots of the caves", 0.4D, AttributeModifier.Operation.ADDITION));
        else step.removeModifier(STEP);
    }

    // --- /cavern -----------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("cavern").requires(source -> source.hasPermission(2)).executes(context -> find(context.getSource(), null));
        for (Stratum stratum : Stratum.values()) root.then(Commands.literal(stratum.id()).executes(context -> find(context.getSource(), stratum)));
        event.getDispatcher().register(root);
    }

    /** The biomes of the caves are written by the caverns themselves: the search of the game never meets them, this one does. */
    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        String[] words = event.getParseResults().getReader().getString().replaceFirst("^/", "").trim().split("\\s+");
        CommandSourceStack source = event.getParseResults().getContext().getSource();
        if (words.length != 3 || !words[0].equals("locate") || !words[1].equals("biome") || !source.hasPermission(2)) return;
        for (Stratum stratum : Stratum.values()) {
            if (!words[2].equals(stratum.biome.location().toString())) continue;
            event.setCanceled(true);
            find(source, stratum);
        }
    }

    private static int find(CommandSourceStack source, @Nullable Stratum wanted) {
        Cavern cavern = !Profiles.server().is(Toggle.FALLENDOR) ? null : Cavern.nearest(source.getServer().overworld().getSeed(), BlockPos.containing(source.getPosition()), wanted);
        if (cavern == null) {
            source.sendFailure(Component.translatable("cave.repalamod.none"));
            return 0;
        }
        BlockPos middle = cavern.middle();
        String place = middle.getX() + " " + middle.getY() + " " + middle.getZ();
        source.sendSuccess(() -> Component.translatable("cave.repalamod.found", cavern.stratum.title(), Component.literal(place).withStyle(style -> style.withColor(ChatFormatting.GREEN).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/execute in minecraft:overworld run tp @s " + place)))), false);
        return Command.SINGLE_SUCCESS;
    }
}
