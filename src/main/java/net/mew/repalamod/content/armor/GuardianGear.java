package net.mew.repalamod.content.armor;

import net.mew.repalamod.content.Details;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.boss.BossKind;
import net.mew.repalamod.content.boss.GuardianBossEntity;
import net.mew.repalamod.content.expedition.Expeditions;
import net.mew.repalamod.material.ModArmorMaterial;
import net.mew.repalamod.material.ToolMaterial;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * The equipment of the four guardians, in three tiers, found in their dungeons only. It is made against its own guardian: each piece
 * softens the blows of that guardian and of what serves it, and the sword strikes them harder. The figures are choices of this mod.
 */
@Mod.EventBusSubscriber(modid = RepalamodMod.MODID)
public final class GuardianGear {
    public enum Tier {
        PLAIN("", Rarity.UNCOMMON, 36, new int[] {3, 6, 8, 3}, 2.0F, 0.0F, 3.9F, 3, 10),
        REINFORCED("_reinforced", Rarity.RARE, 42, new int[] {3, 6, 8, 4}, 2.7F, 0.05F, 4.7F, 4, 20),
        LEGENDARY("_legendary", Rarity.EPIC, 50, new int[] {4, 6, 8, 4}, 3.2F, 0.1F, 5.6F, 5, 30);

        private final String suffix;
        private final Rarity rarity;
        private final int durability, guard, strike;
        private final int[] protection;
        private final float toughness, steadiness, blow;

        Tier(String suffix, Rarity rarity, int durability, int[] protection, float toughness, float steadiness, float blow, int guard, int strike) {
            this.suffix = suffix;
            this.rarity = rarity;
            this.durability = durability;
            this.protection = protection;
            this.toughness = toughness;
            this.steadiness = steadiness;
            this.blow = blow;
            this.guard = guard;
            this.strike = strike;
        }
    }

    public static final List<String> PIECES = List.of("helmet", "chestplate", "leggings", "boots", "sword");

    private GuardianGear() {}

    public static Map<String, RegistryObject<Item>> register(BiFunction<String, Supplier<Item>, RegistryObject<Item>> registry) {
        Map<String, RegistryObject<Item>> all = new LinkedHashMap<>();
        for (BossKind guardian : BossKind.GUARDIANS) for (Tier tier : Tier.values()) for (String piece : PIECES) {
            String id = guardian.id() + tier.suffix + "_" + piece;
            all.put(id, registry.apply(id, piece.equals("sword") ? () -> new Sword(guardian, tier) : () -> new Armor(guardian, tier, ArmorItem.Type.valueOf(piece.toUpperCase(Locale.ROOT)))));
        }
        return all;
    }

    public static Item get(BossKind guardian, Tier tier, String piece) {
        return ModItems.GUARDIAN_GEAR.get(guardian.id() + tier.suffix + "_" + piece).get();
    }

    /** Out of a hundred; a whole set of one guardian counts twice. */
    public static int guard(LivingEntity wearer, BossKind against) {
        int sum = 0, pieces = 0;
        for (ItemStack stack : wearer.getArmorSlots()) {
            if (!(stack.getItem() instanceof Armor armor) || armor.guardian != against) continue;
            sum += armor.tier.guard;
            pieces++;
        }
        return pieces == 4 ? 2 * sum : sum;
    }

    @Nullable
    private static BossKind side(LivingEntity foe, Player player) {
        return foe instanceof GuardianBossEntity guardian ? guardian.kind() : Expeditions.sideOf(foe, player);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player player && event.getSource().getEntity() instanceof LivingEntity foe) {
            BossKind side = side(foe, player);
            if (side != null) event.setAmount(event.getAmount() * (1 - guard(player, side) / 100.0F));
        } else if (event.getSource().getDirectEntity() instanceof Player player && player.getMainHandItem().getItem() instanceof Sword sword && side(event.getEntity(), player) == sword.guardian) {
            event.setAmount(event.getAmount() * (1 + sword.tier.strike / 100.0F));
        }
    }

    private record Material(BossKind guardian, Tier tier) implements ArmorMaterial {
        private static final Map<BossKind, Map<Tier, Material>> ALL = new EnumMap<>(BossKind.class);

        private static Material of(BossKind guardian, Tier tier) {
            return ALL.computeIfAbsent(guardian, kind -> new EnumMap<>(Tier.class)).computeIfAbsent(tier, each -> new Material(guardian, each));
        }

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return ModArmorMaterial.baseDurability(type) * tier.durability;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return tier.protection[type.getSlot().getIndex()];
        }

        @Override
        public int getEnchantmentValue() {
            return 12 + 2 * tier.ordinal();
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_IRON;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(ModItems.PALADIUM_INGOT.get());
        }

        @Override
        public String getName() {
            return RepalamodMod.MODID + ":" + guardian.id() + tier.suffix;
        }

        @Override
        public float getToughness() {
            return tier.toughness;
        }

        @Override
        public float getKnockbackResistance() {
            return tier.steadiness;
        }
    }

    public static final class Armor extends ArmorItem {
        private final BossKind guardian;
        private final Tier tier;

        private Armor(BossKind guardian, Tier tier, Type type) {
            super(Material.of(guardian, tier), type, new Properties().rarity(tier.rarity));
            this.guardian = guardian;
            this.tier = tier;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            Component name = Component.translatable("entity.repalamod." + guardian.id());
            lines.add(Component.translatable("tooltip.repalamod.guardian_armor", tier.guard, name).withStyle(ChatFormatting.GRAY));
            lines.add(Details.line("tooltip.repalamod.guardian_set"));
        }
    }

    public static final class Sword extends SwordItem {
        private final BossKind guardian;
        private final Tier tier;

        private Sword(BossKind guardian, Tier tier) {
            super(ToolMaterial.PALADIUM.tier(2600 + 1200 * tier.ordinal(), 10, tier.blow, 10), 3, -2.4F, new Item.Properties().rarity(tier.rarity));
            this.guardian = guardian;
            this.tier = tier;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("tooltip.repalamod.guardian_sword", tier.strike, Component.translatable("entity.repalamod." + guardian.id())).withStyle(ChatFormatting.GRAY));
        }
    }
}
