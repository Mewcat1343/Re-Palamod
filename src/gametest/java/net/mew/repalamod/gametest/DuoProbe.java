package net.mew.repalamod.gametest;

import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.corruption.Corruption;
import net.mew.repalamod.content.economy.Economy;
import net.mew.repalamod.content.event.EventPhotos;
import net.mew.repalamod.content.expedition.ExpeditionNetwork;
import net.mew.repalamod.content.expedition.Expeditions;
import net.mew.repalamod.content.faction.Faction;
import net.mew.repalamod.content.faction.Factions;
import net.mew.repalamod.content.hub.Hub;
import net.mew.repalamod.content.travel.Combat;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.profile.Toggle;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Two real clients in one world. "-Drepalamod.duo=host" opens its world to this computer only, and plays the scenario;
 * "-Drepalamod.duo=guest" joins it, and does what the messages starting with "DUO:" say, as a player would.
 */
@Mod.EventBusSubscriber(modid = "repalamod", value = Dist.CLIENT)
public final class DuoProbe {
    private static final String ROLE = System.getProperty("repalamod.duo", "");
    private static final int PORT = 25741;

    private record Step(int ticks, String name, Runnable run) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static boolean opened, planned;
    private static int wait, next, connecting;
    private static BlockPos floor;

    private DuoProbe() {}

    private static void log(String text, Object... values) {
        RepalamodMod.LOGGER.info("DUO " + ROLE + " " + text, values);
    }

    // --- The host ---------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (!ROLE.equals("host") || event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (!opened && !server.getPlayerList().getPlayers().isEmpty()) {
            opened = true;
            server.setUsesAuthentication(false);
            try {
                server.getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"), PORT);
                log("open");
            } catch (Exception error) {
                log("not open: {}", error.toString());
            }
        }
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (!planned) {
            if (players.size() < 2 || ++wait < 100) return;
            planned = true;
            plan(server, players.get(0), players.get(1));
            wait = 0;
        }
        if (next < STEPS.size() && ++wait >= STEPS.get(next).ticks) {
            Step step = STEPS.get(next++);
            wait = 0;
            try {
                step.run.run();
            } catch (Throwable error) {
                log("STEP {} BROKE", step.name, error);
            }
        }
    }

    private static void step(int ticks, String name, Runnable run) {
        STEPS.add(new Step(ticks, name, run));
    }

    private static void check(int ticks, String name, Supplier<Object> seen) {
        step(ticks, name, () -> log("{}: {}", name, seen.get()));
    }

    private static void plan(MinecraftServer server, ServerPlayer host, ServerPlayer guest) {
        ServerLevel level = server.overworld();
        floor = new BlockPos(8, 160, 8);
        Consumer<String> say = text -> guest.sendSystemMessage(Component.literal("DUO:" + text));
        Consumer<String> run = command -> server.getCommands().performPrefixedCommand(host.createCommandSourceStack(), command);
        String name = host.getGameProfile().getName();

        boolean egg = System.getenv("EGG") != null;
        step(1, "floor", () -> {
            for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-24, -1, -24), floor.offset(24, -1, 24))) level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
            level.setDayTime(6000);
            for (ServerPlayer player : List.of(host, guest)) player.setGameMode(GameType.SURVIVAL);
            host.teleportTo(level, 8.5, 160, 8.5, 0, 0);
            guest.teleportTo(level, 8.5, 160, 12.5, 180, 0);
            guest.getInventory().clearContent();
            log("profile {} for {} and {}", Profiles.server().preset(), name, guest.getGameProfile().getName());
        });
        if (egg) {
            step(40, "egg", () -> {
                EventPhotos.show(level, floor, "egg");
                host.teleportTo(level, 5.5, 160, 13.5, -150, 5);
                guest.teleportTo(level, 8.5, 160, 11.5, 180, 20);
            });
            step(30, "take", () -> say.accept("use 8 160 8"));
            check(60, "guest has it", () -> level.getBlockState(floor) + ", " + ((net.mew.repalamod.content.event.EventEntity) level.getBlockEntity(floor)).progress() + " s, glows " + guest.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING));
            step(1, "photo", () -> guestless("photo egg"));
            step(20, "kill", () -> guest.hurt(guest.damageSources().playerAttack(host), 1000));
            check(50, "host has it", () -> level.getBlockState(floor) + ", " + ((net.mew.repalamod.content.event.EventEntity) level.getBlockEntity(floor)).progress() + " s, glows " + host.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING));
            check(1820, "won", () -> level.getBlockState(floor) + ", " + level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(floor).inflate(5)).size() + " goods, money " + net.mew.repalamod.content.economy.Economy.of(server).money(host));
            step(20, "end", () -> {
                log("END");
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().stop());
            });
            return;
        }
        step(60, "profile", () -> say.accept("profile"));

        step(20, "create", () -> run.accept("f create Reds"));
        step(5, "invite", () -> run.accept("f invite " + guest.getGameProfile().getName()));
        step(5, "join", () -> say.accept("command f join Reds"));
        check(20, "same faction", () -> Factions.of(server).of(host) != null && Factions.of(server).of(host) == Factions.of(server).of(guest));
        step(1, "chest", () -> {
            run.accept("f chest");
            host.containerMenu.getSlot(4).set(new ItemStack(Items.DIAMOND, 5));
            host.closeContainer();
            say.accept("command f chest");
        });
        step(20, "take", () -> say.accept("take 4"));
        check(20, "taken from the shared chest", () -> guest.getInventory().countItem(Items.DIAMOND) + " diamonds, menu " + guest.containerMenu.getClass().getSimpleName());
        step(1, "close", guest::closeContainer);
        step(1, "bank", () -> say.accept("command f deposit 40"));
        check(20, "bank", () -> Factions.of(server).of(host).bank());
        step(5, "hit a friend", () -> say.accept("attack " + name));
        check(20, "friend unhurt", () -> host.getHealth() == host.getMaxHealth() && !Combat.fights(host));
        step(1, "leave", () -> say.accept("command f leave"));
        check(20, "left", () -> Factions.of(server).of(guest) == null);
        step(1, "claim", () -> run.accept("f claim"));
        step(10, "dig", () -> say.accept("dig 8 159 10"));
        check(60, "claimed ground kept", () -> level.getBlockState(new BlockPos(8, 159, 10)).is(Blocks.GRASS_BLOCK) + ", claimed by " + (Factions.of(server).at(Faction.Claim.of(level, floor)) != null));
        step(1, "disband", () -> run.accept("f disband"));
        check(5, "faction after disbanding", () -> String.valueOf(Factions.of(server).of(host)));

        long[] money = new long[2];
        step(1, "pay", () -> {
            money[0] = Economy.of(server).money(host);
            money[1] = Economy.of(server).money(guest);
            say.accept("command pay " + name + " 50");
        });
        check(20, "paid", () -> Economy.of(server).money(host) - money[0] + ", " + (Economy.of(server).money(guest) - money[1]));
        step(1, "sell", () -> {
            host.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PALADIUM_INGOT.get(), 7));
            log("listed: {}", Economy.of(server).list(host, 30).message().getString());
        });
        step(5, "buy", () -> say.accept("buy"));
        check(80, "bought", () -> guest.getInventory().countItem(ModItems.PALADIUM_INGOT.get()) + " ingots, money " + (Economy.of(server).money(guest) - money[1]) + " and " + (Economy.of(server).money(host) - money[0]));

        step(1, "tpa", () -> {
            guest.teleportTo(level, 25.5, 160, 25.5, 180, 0);
            say.accept("command tpa " + name);
        });
        step(20, "accept", () -> run.accept("tpaccept"));
        check(130, "distance after /tpa", () -> guest.distanceTo(host));

        step(1, "looks", () -> {
            guest.teleportTo(level, 8.5, 160, 13.5, 180, 5);
            host.teleportTo(level, 8.5, 160, 8.5, 0, 0);
            host.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.JETPACK.get()));
            host.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PALADIUM_SWORD.get()));
        });
        step(30, "photo", () -> say.accept("photo jetpack"));
        step(20, "glider", () -> {
            host.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            host.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HANG_GLIDER.get()));
            host.getMainHandItem().getOrCreateTag().putBoolean("Open", true);
            host.teleportTo(level, 8.5, 190, 2.5, 0, 0);
        });
        step(20, "photo", () -> {
            log("host at {} after 20 ticks of gliding from 190", host.position());
            guest.setGameMode(GameType.SPECTATOR);
            look(guest, host, new Vec3(3.2, 1.8, 3.4));
        });
        step(6, "photo", () -> {
            look(guest, host, new Vec3(3.2, 1.8, 3.4));
            say.accept("photo glider");
        });
        step(3, "photo", () -> look(guest, host, new Vec3(-2.5, -0.5, 4)));
        step(6, "photo", () -> {
            look(guest, host, new Vec3(-2.5, -0.5, 4));
            say.accept("photo glider2");
        });
        step(3, "flight", () -> {
            host.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            host.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.JETPACK.get()));
            host.teleportTo(level, 8.5, 160, 8.5, 0, 0);
            look(guest, host, new Vec3(1.6, 1.8, -2.8));
        });
        step(20, "photo", () -> say.accept("photo jetpack2"));
        step(5, "saddle", () -> {
            guest.setGameMode(GameType.SURVIVAL);
            guest.teleportTo(level, 8.5, 160, 10.5, 180, 0);
            guest.getInventory().setItem(guest.getInventory().selected, new ItemStack(ModItems.PLAYER_SADDLE.get()));
        });
        step(10, "refused", () -> say.accept("interact " + name));
        check(10, "rides without leave", () -> guest.isPassenger());
        step(1, "agree", () -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.keyShift.setDown(true)));
        step(10, "ride", () -> say.accept("interact " + name));
        check(20, "rides", () -> guest.getVehicle() == host);
        step(1, "photo", () -> Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().options.keyShift.setDown(false);
            Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        }));
        step(15, "photo", () -> guestless("photo saddle"));
        step(5, "off", () -> {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            guest.stopRiding();
            guest.getInventory().clearContent();
            BlockPos safe = floor.offset(5, 0, 5);
            level.setBlockAndUpdate(safe, ModBlocks.SAFE.get().defaultBlockState());
            ModBlocks.SAFE.get().setPlacedBy(level, safe, level.getBlockState(safe), host, new ItemStack(ModBlocks.SAFE.get()));
            guest.teleportTo(level, 13.5, 160, 15.5, 180, 20);
        });
        step(20, "safe", () -> say.accept("use 13 160 13"));
        check(15, "guest opens the safe of the host", () -> guest.containerMenu != guest.inventoryMenu);
        step(1, "dig", () -> say.accept("dig 13 160 13"));
        check(20, "safe kept", () -> level.getBlockState(new BlockPos(13, 160, 13)).is(ModBlocks.SAFE.get()));

        step(40, "event", () -> EventPhotos.show(level, floor.offset(0, 0, 0), "supply"));
        step(40, "photo", () -> say.accept("photo event"));
        step(20, "event over", () -> run.accept("event stop"));

        // a hall as the world makes them: both walk in, the doors shut, both are let out
        BlockPos hub = floor.offset(0, 1, -48);
        String at = hub.getX() + " " + hub.getY() + " " + hub.getZ();
        step(40, "hall", () -> {
            new net.mew.repalamod.content.expedition.Hall(hub.below(), net.mew.repalamod.content.boss.BossKind.NIMBRIA, 1).build(level);
            host.setGameMode(GameType.CREATIVE);
            host.teleportTo(level, hub.getX() - 0.5, hub.getY(), hub.getZ() + 3.5, 180, 10);
            guest.teleportTo(level, hub.getX() + 1.5, hub.getY(), hub.getZ() + 3.5, 180, 10);
            host.getInventory().add(new ItemStack(ModItems.NIMBRIA_KEY.get(), 2));
        });
        step(40, "lobby", () -> net.mew.repalamod.content.expedition.ExpeditionLobbies.join(host, hub));
        step(10, "lobby", () -> say.accept("use " + at));
        step(20, "lobby photo", () -> say.accept("photo lobby"));
        step(5, "start", () -> guestless("start " + at));
        check(60, "expedition", () -> "running " + (Expeditions.of(host) != null) + ", together " + (Expeditions.of(host) == Expeditions.of(guest)));
        step(80, "expedition photo", () -> say.accept("photo expedition"));
        step(10, "walk out", () -> guest.teleportTo(level, 8.5, 160, 12.5, 180, 0));
        check(40, "guest outside", () -> "at " + guest.position() + ", still in it " + (Expeditions.of(guest) != null));
        // the two players stay the same objects only as long as nobody dies: the end is closed by hand
        step(1, "over", () -> {
            for (ServerPlayer player : List.of(host, guest)) net.mew.repalamod.content.expedition.DungeonPhotos.leave(player);
            host.teleportTo(level, 10.5, 160, 10.5, 180, 0);
            guest.teleportTo(level, 8.5, 160, 12.5, 180, 0);
        });
        check(60, "after leaving", () -> host.position() + " " + guest.position() + ", still in it " + (Expeditions.of(host) != null || Expeditions.of(guest) != null));

        step(1, "corrupted", () -> {
            guest.teleportTo(level, 5.5, 160, 10.5, 180, 20);
            guest.setGameMode(GameType.SURVIVAL);
        });
        step(1, "corruption", () -> {
            Profiles.change(server, Toggle.CORRUPTION, true);
            Corruption.add(guest, 60);
        });
        step(50, "photo", () -> say.accept("photo corrupted"));
        check(20, "corruption", () -> "corruption " + Corruption.of(guest));
        step(1, "home", () -> {
            Corruption.add(guest, -100);
            Profiles.change(server, Toggle.CORRUPTION, false);
            guest.teleportTo(level, 8.5, 160, 11.5, 180, 0);
            host.teleportTo(level, 8.5, 160, 9.5, 0, 0);
            host.setGameMode(GameType.SURVIVAL);
            host.setHealth(20);
        });

        step(80, "outpost", () -> {
            level.setBlockAndUpdate(floor, net.mew.repalamod.registry.ModBlocks.OUTPOST_TOTEM.get().defaultBlockState());
            host.teleportTo(level, 8.5, 160, 40.5, 180, 0);
            guest.teleportTo(level, 8.5, 160, 12.5, 180, 0);
        });
        check(100, "alone", () -> totem(level).progress() + ", guards " + totem(level).guards().size());
        step(1, "rival", () -> host.teleportTo(level, 11.5, 160, 11.5, 135, 0));
        step(40, "photo", () -> say.accept("photo outpost"));
        check(60, "disputed", () -> totem(level).progress() + ", guards " + totem(level).guards().size());
        step(1, "last second", () -> {
            host.teleportTo(level, 8.5, 160, 40.5, 180, 0);
            guest.setHealth(20);
            guest.teleportTo(level, 8.5, 160, 11.5, 180, 0);
            for (java.util.UUID id : totem(level).guards()) if (level.getEntity(id) != null) level.getEntity(id).discard();
            var tag = totem(level).saveWithoutMetadata();
            tag.putInt("Progress", net.mew.repalamod.content.outpost.OutpostTotemEntity.CONQUEST - 2);
            tag.putInt("Waves", 3);
            totem(level).load(tag);
        });
        check(70, "conquered", () -> "owner " + totem(level).ownerName() + ", goods " + totem(level).goods() + ", progress " + totem(level).progress() + ", guards " + totem(level).guards().size() + ", guest at " + guest.position() + " health " + guest.getHealth() + ", host at " + host.position());
        step(1, "stranger", () -> guestless("use 8 160 8"));
        step(1, "stranger near", () -> host.teleportTo(level, 8.5, 160, 10.5, 180, 20));
        step(20, "stranger", () -> guestless("use 8 160 8"));
        check(15, "after a stranger's click", () -> "goods " + totem(level).goods());
        step(1, "winner", () -> guest.teleportTo(level, 8.5, 160, 11.5, 180, 20));
        step(20, "winner", () -> say.accept("use 8 160 8"));
        check(15, "after the winner's click", () -> "goods " + totem(level).goods());
        step(1, "clean", () -> {
            level.removeBlock(floor, false);
            guest.getInventory().clearContent();
            run.accept("f create Blues");
            run.accept("f claim");
            run.accept("f sethome");
            level.setBlockAndUpdate(floor.offset(0, 0, 12), net.mew.repalamod.registry.ModBlocks.HOME_FINDER.get().defaultBlockState());
            guest.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.mew.repalamod.registry.ModItems.ENDIUM_COMPASS.get()));
        });
        check(30, "compass", () -> "points to " + net.mew.repalamod.content.compass.MetalCompassItem.target(guest.getMainHandItem()) + ", prey at " + host.blockPosition());
        step(1, "sees the needle", () -> say.accept("needle"));
        step(5, "finder", () -> {
            guest.getInventory().clearContent();
            guest.teleportTo(level, 8.5, 160, 22.5, 180, 20);
        });
        step(20, "finder", () -> say.accept("use 8 160 20"));
        check(20, "finder", () -> "guest at " + guest.position() + ", " + level.getBlockState(floor.offset(0, 0, 12)));
        step(1, "clean", () -> {
            level.removeBlock(floor.offset(0, 0, 12), false);
            run.accept("f disband");
            guest.teleportTo(level, 8.5, 160, 11.5, 180, 0);
            host.teleportTo(level, 8.5, 160, 9.5, 0, 0);
            host.setHealth(20);
            guest.setHealth(20);
        });

        step(80, "fight", () -> say.accept("attack " + name));
        check(15, "fight", () -> "host " + host.getHealth() + ", in combat: " + Combat.fights(host) + " " + Combat.fights(guest));
        step(1, "flee", () -> say.accept("command spawn"));
        check(110, "guest held", () -> guest.distanceTo(host));
        step(1, "hit again", () -> say.accept("attack " + name));
        check(5, "guest's pass", () -> net.mew.repalamod.content.quest.SeasonPass.of(server).answer(guest, new net.mew.repalamod.content.hub.Hub.Ask(net.mew.repalamod.content.hub.Hub.Page.PASS, net.mew.repalamod.content.hub.Hub.Action.SHOW, "", 0, 0)).points() + " points");
        step(5, "bounty", () -> {
            var economy = net.mew.repalamod.content.economy.Economy.of(server);
            economy.change(host, 5000);
            host.server.getCommands().performPrefixedCommand(host.createCommandSourceStack(), "bounty " + guest.getGameProfile().getName() + " 1500");
        });
        check(20, "bounty placed", () -> net.mew.repalamod.content.economy.Bounties.of(server).all() + ", host has " + net.mew.repalamod.content.economy.Economy.of(server).money(host));
        step(1, "strike back", () -> guest.hurt(guest.damageSources().playerAttack(host), 1));
        step(10, "quit", () -> say.accept("quit"));
        check(40, "players after quitting", () -> server.getPlayerList().getPlayerCount() + ", guest dead: " + guest.isDeadOrDying() + ", bounties " + net.mew.repalamod.content.economy.Bounties.of(server).all() + ", host has " + net.mew.repalamod.content.economy.Economy.of(server).money(host));
        step(20, "end", () -> {
            log("END");
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().stop());
        });
    }

    private static net.mew.repalamod.content.outpost.OutpostTotemEntity totem(ServerLevel level) {
        return (net.mew.repalamod.content.outpost.OutpostTotemEntity) level.getBlockEntity(floor);
    }

    private static void look(ServerPlayer from, ServerPlayer at, Vec3 offset) {
        Vec3 eye = at.position().add(offset), way = at.position().add(0, 1.2, 0).subtract(eye);
        from.teleportTo(from.serverLevel(), eye.x, eye.y - from.getEyeHeight(), eye.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
    }

    /** What the host's own client does. */
    private static void guestless(String order) {
        Minecraft.getInstance().execute(() -> obey(Minecraft.getInstance(), order));
    }

    // --- The guest --------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (ROLE.isEmpty() || event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.options.pauseOnLostFocus = false;
        minecraft.getToasts().clear();
        if (!ROLE.equals("guest") || minecraft.level != null) return;
        boolean lost = minecraft.screen instanceof DisconnectedScreen;
        if (!(minecraft.screen instanceof TitleScreen) && !lost) return;
        if (++connecting % 100 != 60) return;
        if (connecting > 2400) minecraft.stop();
        ConnectScreen.startConnecting(new TitleScreen(), minecraft, new ServerAddress("127.0.0.1", PORT), new ServerData("Duo", "127.0.0.1:" + PORT, false), false);
    }

    @SubscribeEvent
    public static void onChat(ClientChatReceivedEvent.System event) {
        String text = event.getMessage().getString();
        if (ROLE.isEmpty()) return;
        if (!ROLE.equals("guest") || !text.startsWith("DUO:")) {
            log("reads: {}", text);
            return;
        }
        event.setCanceled(true);
        obey(Minecraft.getInstance(), text.substring(4));
    }

    private static void obey(Minecraft minecraft, String order) {
        String[] words = order.split(" ");
        switch (words[0]) {
            case "profile" -> log("profile {}", Profiles.of(minecraft.level).preset());
            case "command" -> minecraft.player.connection.sendCommand(order.substring(8));
            case "attack" -> {
                for (Player player : minecraft.level.players()) {
                    if (!player.getGameProfile().getName().equals(words[1])) continue;
                    minecraft.gameMode.attack(minecraft.player, player);
                    minecraft.player.swing(InteractionHand.MAIN_HAND);
                }
            }
            case "interact" -> {
                for (Player player : minecraft.level.players()) if (player.getGameProfile().getName().equals(words[1])) log("interacts: {}", minecraft.gameMode.interact(minecraft.player, player, InteractionHand.MAIN_HAND));
            }
            case "take" -> minecraft.gameMode.handleInventoryMouseClick(minecraft.player.containerMenu.containerId, Integer.parseInt(words[1]), 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, minecraft.player);
            case "dig" -> minecraft.gameMode.startDestroyBlock(pos(words), Direction.UP);
            case "use" -> log("used {}", minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos(words)), Direction.SOUTH, pos(words), false)));
            case "start" -> RepalamodMod.PACKET_HANDLER.sendToServer(new ExpeditionNetwork.LobbyClick(pos(words), ExpeditionNetwork.Click.START, 0));
            case "buy" -> {
                Hub.onMarket = market -> {
                    log("market: {} offers, {}", market.offers().size(), market.message().getString());
                    Hub.onMarket = answer -> log("market: {} offers, {}", answer.offers().size(), answer.message().getString());
                    if (!market.offers().isEmpty()) RepalamodMod.PACKET_HANDLER.sendToServer(new Hub.Ask(Hub.Page.MARKET, Hub.Action.TAKE, "", market.offers().get(0).id(), 0));
                };
                RepalamodMod.PACKET_HANDLER.sendToServer(new Hub.Ask(Hub.Page.MARKET, Hub.Action.SHOW, "", 0, 0));
            }
            case "photo" -> Screenshot.grab(minecraft.gameDirectory, "duo-" + words[1] + ".png", minecraft.getMainRenderTarget(), message -> log("photo {} with {} on the screen", words[1], minecraft.screen));
            case "needle" -> log("needle to {}", net.mew.repalamod.content.compass.MetalCompassItem.target(minecraft.player.getMainHandItem()));
            case "quit" -> minecraft.stop();
            default -> log("unknown order {}", order);
        }
    }

    private static BlockPos pos(String[] words) {
        return new BlockPos(Integer.parseInt(words[1]), Integer.parseInt(words[2]), Integer.parseInt(words[3]));
    }
}
