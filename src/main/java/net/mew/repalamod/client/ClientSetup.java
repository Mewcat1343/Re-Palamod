package net.mew.repalamod.client;

import net.minecraft.client.Minecraft;
import net.mew.repalamod.registry.ModTabs;
import net.mew.repalamod.profile.Profiles;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.alchemy.FluidLook;
import net.mew.repalamod.client.cave.GeodeCrackerScreen;
import net.mew.repalamod.client.cave.GeodeCrusherScreen;
import net.mew.repalamod.client.corruption.PurificationScreen;
import net.mew.repalamod.client.golem.FoodMachineScreen;
import net.mew.repalamod.client.golem.GolemScreen;
import net.mew.repalamod.client.golem.GuardianBoxScreen;
import net.mew.repalamod.client.golem.KeeperScreen;
import net.mew.repalamod.client.golem.RenamerScreen;
import net.mew.repalamod.client.mount.MountInventoryScreen;
import net.mew.repalamod.content.gadget.CaptureStoneItem;
import net.mew.repalamod.content.gadget.HangGliderItem;
import net.mew.repalamod.content.gadget.MagnetItem;
import net.mew.repalamod.content.grapple.GrappleItem;
import net.mew.repalamod.content.legendary.GodPickaxeItem;
import net.mew.repalamod.content.legendary.LuckySwordItem;
import net.mew.repalamod.content.compass.MetalCompassItem;
import net.mew.repalamod.content.portal.MetalPortalBlock;
import net.mew.repalamod.content.portal.PortalKeyItem;
import net.mew.repalamod.content.treasure.FlaskItem;
import net.mew.repalamod.registry.ModBlocks;
import net.mew.repalamod.registry.ModItems;
import net.mew.repalamod.content.backpack.BackpackMenuTypes;
import net.mew.repalamod.client.screens.BackpackScreen;
import net.mew.repalamod.client.screens.CobblebreakerScreen;
import net.mew.repalamod.client.screens.CrusherScreen;
import net.mew.repalamod.client.screens.DrawbridgeScreen;
import net.mew.repalamod.client.screens.GrinderScreen;
import net.mew.repalamod.client.screens.MetalChestScreen;
import net.mew.repalamod.client.screens.PalafurnaceScreen;
import net.mew.repalamod.client.screens.PalamachineScreen;
import net.mew.repalamod.content.alchemy.GlueBlock;
import net.mew.repalamod.content.block.ElevatorBlock;
import net.mew.repalamod.content.machine.MachineRegistry;
import net.mew.repalamod.content.grinder.GrinderRegistry;
import net.mew.repalamod.content.furnace.PalafurnaceRegistry;
import net.mew.repalamod.content.golem.GolemItems;
import net.mew.repalamod.content.mount.MountGemItem;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.List;

@Mod.EventBusSubscriber(modid = "repalamod", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        Profiles.onClientChange = () -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null && minecraft.player != null) ModTabs.rebuild(minecraft.level.enabledFeatures(), minecraft.options.operatorItemsTab().get() && minecraft.player.canUseGameMasterBlocks(), minecraft.level.registryAccess());
        };
        event.enqueueWork(() -> {
            MenuScreens.register(BackpackMenuTypes.BACKPACK.get(), BackpackScreen::new);
            MenuScreens.register(PalafurnaceRegistry.PALAFURNACE_MENU.get(), PalafurnaceScreen::new);
            MenuScreens.register(GrinderRegistry.GRINDER_MENU.get(), GrinderScreen::new);
            MenuScreens.register(MachineRegistry.COBBLEBREAKER_MENU.get(), CobblebreakerScreen::new);
            MenuScreens.register(MachineRegistry.PALAMACHINE_MENU.get(), PalamachineScreen::new);
            MenuScreens.register(MachineRegistry.CRUSHER_MENU.get(), CrusherScreen::new);
            MenuScreens.register(MachineRegistry.DRAWBRIDGE_MENU.get(), DrawbridgeScreen::new);
            MenuScreens.register(MachineRegistry.METAL_ANVIL_MENU.get(), AnvilScreen::new);
            MenuScreens.register(MachineRegistry.METAL_CHEST_MENU.get(), MetalChestScreen::new);
            MenuScreens.register(MachineRegistry.GOLEM_MENU.get(), GolemScreen::new);
            MenuScreens.register(MachineRegistry.GUARDIAN_BOX_MENU.get(), GuardianBoxScreen::new);
            MenuScreens.register(MachineRegistry.FOOD_MACHINE_MENU.get(), FoodMachineScreen::new);
            MenuScreens.register(MachineRegistry.GEODE_CRACKER_MENU.get(), GeodeCrackerScreen::new);
            MenuScreens.register(MachineRegistry.GEODE_CRUSHER_MENU.get(), GeodeCrusherScreen::new);
            MenuScreens.register(MachineRegistry.PURIFICATION_MENU.get(), PurificationScreen::new);
            MenuScreens.register(MachineRegistry.KEEPER_MENU.get(), KeeperScreen::new);
            GolemItems.onRename = name -> Minecraft.getInstance().setScreen(new RenamerScreen(name));
            MenuScreens.register(MachineRegistry.MOUNT_MENU.get(), MountInventoryScreen::new);
            ItemProperties.register(ModItems.MOUNT_GEMSTONE.get(), RepalamodMod.id("tame"), (stack, level, entity, seed) -> MountGemItem.isTame(stack) ? 1 : 0);
            registerBowAnimation(ModItems.PALADIUM_BOW.get());
            ItemProperties.register(ModItems.FLASK_BOTTLE.get(), RepalamodMod.id("fill"), (stack, level, entity, seed) -> FlaskItem.look(stack) / 6.0F);
            ItemProperties.register(ModItems.GOD_PICKAXE.get(), RepalamodMod.id("level"), (stack, level, entity, seed) -> GodPickaxeItem.level(stack) / (float) GodPickaxeItem.MAX_LEVEL);
            for (var compass : List.of(ModItems.AMETHYST_COMPASS, ModItems.TITANE_COMPASS, ModItems.PALADIUM_COMPASS, ModItems.ENDIUM_COMPASS)) {
                ItemProperties.register(compass.get(), new ResourceLocation("angle"), new CompassItemPropertyFunction((level, stack, entity) -> MetalCompassItem.target(stack)));
            }
            ItemProperties.register(ModItems.PORTAL_KEY.get(), RepalamodMod.id("metal"), (stack, level, entity, seed) -> PortalKeyItem.metal(stack));
            ItemProperties.register(ModItems.LUCKY_SWORD.get(), RepalamodMod.id("luck"), (stack, level, entity, seed) -> LuckySwordItem.luck(stack) / 3.0F);
            ItemProperties.register(ModItems.MAGNET.get(), RepalamodMod.id("on"), (stack, level, entity, seed) -> MagnetItem.isOn(stack) ? 1 : 0);
            ItemProperties.register(ModItems.HANG_GLIDER.get(), RepalamodMod.id("on"), (stack, level, entity, seed) -> HangGliderItem.showsSail(entity, stack) ? 1 : 0);
            ItemProperties.register(ModItems.CAPTURE_STONE.get(), RepalamodMod.id("full"), (stack, level, entity, seed) -> CaptureStoneItem.holds(stack) ? 1 : 0);
            for (Item rod : new Item[] {ModItems.PALADIUM_FISHING_ROD.get(), ModItems.ENDIUM_FISHING_ROD.get()}) {
                ItemProperties.register(rod, new ResourceLocation("cast"), (stack, level, entity, seed) ->
                        entity instanceof Player player && player.fishing != null && (player.getMainHandItem() == stack || player.getOffhandItem() == stack && !(player.getMainHandItem().getItem() instanceof FishingRodItem)) ? 1 : 0);
            }
            for (Item rope : new Item[] {ModItems.GRAPPLE.get(), ModItems.SPIDER_GLOVE.get()}) {
                ItemProperties.register(rope, RepalamodMod.id("pulling"), (stack, level, entity, seed) -> GrappleItem.pulling(stack, entity));
            }
        });
    }

    /** One grey picture, in the colour of the metal. */
    @SubscribeEvent
    public static void onColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> state.getValue(MetalPortalBlock.METAL).color, ModBlocks.METAL_PORTAL.get());
        event.register((state, level, pos, tint) -> ElevatorBlock.tint(state.getValue(ElevatorBlock.COLOR)), ModBlocks.ELEVATOR.get());
        event.register((state, level, pos, tint) -> state.getValue(GlueBlock.BALL).color, ModBlocks.GLUE.get());
    }

    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 0 ? -1 : FlaskItem.doses(stack) > 0 ? PotionUtils.getColor(FlaskItem.potion(stack)) : FluidLook.color(FlaskItem.fluid(stack)), ModItems.FLASK_BOTTLE.get());
    }

    /** Same item properties as the vanilla bow, so the model can show the string being pulled. */
    private static void registerBowAnimation(Item bow) {
        ItemProperties.register(bow, new ResourceLocation("pull"), (stack, level, entity, seed) ->
                entity == null || entity.getUseItem() != stack ? 0.0F
                        : (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F);
        ItemProperties.register(bow, new ResourceLocation("pulling"), (stack, level, entity, seed) ->
                entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
    }
}
