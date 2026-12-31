package net.mew.repalamod.content.treasure;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.gadget.GadgetItem;
import net.mew.repalamod.content.gadget.Gadgets;
import net.mew.repalamod.content.lucky.LuckyBlock;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.time.Month;
import java.time.temporal.ChronoUnit;

/** Tickets and lucky blocks of the events: monsters carry those of the day, by the calendar of the server. */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class Seasons {
    private static final float TICKET_CHANCE = 0.03F, LUCKY_CHANCE = 0.01F;
    private static final int EASTER_DAYS = 7;

    private Seasons() {}

    public static GadgetItem.Action open(String ticket) {
        return (player, stack) -> Gadgets.open(player, "gameplay/ticket/" + ticket);
    }

    private static boolean easterTime(LocalDate day) {
        return Math.abs(ChronoUnit.DAYS.between(easter(day.getYear()), day)) <= EASTER_DAYS;
    }

    @Nullable
    public static Item ticketOf(LocalDate day) {
        if (easterTime(day)) return ModItems.EASTER_TICKET.get();
        return switch (day.getMonth()) {
            case MARCH -> ModItems.MARCH_TICKET.get();
            case MAY -> ModItems.MAY_TICKET.get();
            case SEPTEMBER -> ModItems.SEPTEMBER_TICKET.get();
            case JUNE -> ModItems.JUNE_TICKET.get();
            case JULY -> ModItems.JULY_TICKET.get();
            case AUGUST -> ModItems.AUGUST_TICKET.get();
            default -> null;
        };
    }

    @Nullable
    public static Block luckyBlockOf(LocalDate day) {
        if (easterTime(day)) return ModBlocks.EASTER_LUCKY_BLOCK.get();
        return switch (day.getMonth()) {
            case MARCH -> ModBlocks.MARCH_LUCKY_BLOCK.get();
            case MAY -> ModBlocks.MAY_LUCKY_BLOCK.get();
            case JUNE -> ModBlocks.JUNE_LUCKY_BLOCK.get();
            case JULY -> ModBlocks.JULY_LUCKY_BLOCK.get();
            case AUGUST -> ModBlocks.AUGUST_LUCKY_BLOCK.get();
            case SEPTEMBER -> ModBlocks.SEPTEMBER_LUCKY_BLOCK.get();
            case OCTOBER -> ModBlocks.HALLOWEEN_LUCKY_BLOCK.get();
            case NOVEMBER -> ModBlocks.NOVEMBER_LUCKY_BLOCK.get();
            case DECEMBER -> ModBlocks.CHRISTMAS_LUCKY_BLOCK.get();
            default -> null;
        };
    }

    /** The lucky blocks of a season are only for sale during it, and the black ones around Black Friday. */
    public static boolean sold(Item item, LocalDate day) {
        if (!(Block.byItem(item) instanceof LuckyBlock lucky)) return true;
        if (!Profiles.server().is(Toggle.LUCKY_BLOCKS)) return false;
        return switch (lucky.pool()) {
            case PALADIUM, FINDIUM -> true;
            case BLACK -> day.getMonth() == Month.NOVEMBER && day.getDayOfMonth() >= 20;
            default -> Profiles.server().is(Toggle.SEASONS) && luckyBlockOf(day) == lucky;
        };
    }

    /** Easter Sunday in the Gregorian calendar (Meeus, Jones and Butcher). */
    public static LocalDate easter(int year) {
        int a = year % 19, b = year / 100, c = year % 100;
        int h = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30;
        int l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7;
        int days = h + l - 7 * ((a + 11 * h + 22 * l) / 451) + 114;
        return LocalDate.of(year, days / 31, days % 31 + 1);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead instanceof Enemy) || !(event.getSource().getEntity() instanceof Player) || !Profiles.server().is(Toggle.SEASONS)) return;
        LocalDate today = LocalDate.now();
        drop(event, ticketOf(today), TICKET_CHANCE);
        if (Profiles.server().is(Toggle.LUCKY_BLOCKS)) drop(event, luckyBlockOf(today), LUCKY_CHANCE);
    }

    private static void drop(LivingDropsEvent event, @Nullable ItemLike item, float chance) {
        LivingEntity dead = event.getEntity();
        if (item == null || dead.getRandom().nextFloat() >= chance) return;
        event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), new ItemStack(item)));
    }
}
