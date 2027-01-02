package net.mew.repalamod.client.expedition;

import net.mew.repalamod.client.gui.MenuEffects;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.client.gui.PaladiumGui;
import net.mew.repalamod.content.expedition.Boost;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Offer;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.OfferKind;
import net.mew.repalamod.content.expedition.ExpeditionNetwork.Pick;
import net.mew.repalamod.content.expedition.ExpeditionRun;
import net.mew.repalamod.content.expedition.Rarity;
import net.mew.repalamod.content.expedition.RoomKind;
import net.mew.repalamod.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Up to three cards: the next room, a power, or what the merchant sells. */
public class ExpeditionCardsScreen extends Screen implements MenuEffects.Window {
    private static final int CARD_W = 112, CARD_H = 132, BANNER_W = 76, BANNER_H = 122, GAP = 12;
    private final Offer offer;
    private int age;

    public ExpeditionCardsScreen(Offer offer) {
        super(Component.translatable("screen.repalamod.expedition." + offer.kind().name().toLowerCase()));
        this.offer = offer;
    }

    private int x(int i) {
        int count = offer.cards().length;
        return (width - count * CARD_W - (count - 1) * GAP) / 2 + i * (CARD_W + GAP);
    }

    private int y() {
        return Math.max(26, height / 2 - 92);
    }

    @Override
    public void tick() {
        age++;
    }

    private int at(double mouseX, double mouseY) {
        // a short rest first: the click that ends a fight must not choose
        if (age < 6) return -1;
        for (int i = 0; i < offer.cards().length; i++) if (PaladiumGui.inside(mouseX, mouseY, x(i), y(), CARD_W, CARD_H + 44)) return i;
        return -1;
    }

    private boolean affordable(int i) {
        return offer.prices().length == 0 || offer.prices()[i] <= offer.shards();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        MenuEffects.background(this, g);
        int over = at(mouseX, mouseY);
        PaladiumGui.title(g, title, (width - Math.min(width - 20, PaladiumGui.titleWidth(title))) / 2.0F, y() - 24, width - 20);
        for (int i = 0; i < offer.cards().length; i++) {
            int x = x(i), y = y() - (i == over ? 4 : 0);
            Component name, text;
            int color = PaladiumGui.WHITE;
            if (offer.kind() == OfferKind.ROOMS) {
                RoomKind kind = RoomKind.values()[offer.cards()[i]];
                ExpeditionClient.sprite(g, "banner_" + kind.id(), x + (CARD_W - BANNER_W) / 2, y, BANNER_W, BANNER_H);
                name = Component.translatable("expedition.repalamod." + kind.id());
                text = Component.translatable("expedition.repalamod." + kind.id() + ".info");
            } else {
                Boost boost = offer.kind() == OfferKind.BOOSTS ? Boost.values()[offer.cards()[i]] : null;
                ExpeditionRun.Goods goods = boost == null ? ExpeditionRun.Goods.values()[offer.cards()[i]] : null;
                Rarity rarity = boost != null ? boost.rarity : goods == ExpeditionRun.Goods.LIFE ? Rarity.EPIC : Rarity.RARE;
                ItemStack icon = boost != null ? new ItemStack(boost.icon.get()) : new ItemStack(switch (goods) {
                    case CARE -> Items.GOLDEN_CARROT;
                    case BOOST -> Items.NETHER_STAR;
                    case LIFE -> ModItems.ENDIUM_HEART.get();
                });
                Component tag = boost != null ? Component.translatable("rarity.repalamod." + rarity.id()) : Component.translatable("screen.repalamod.expedition.price", offer.prices()[i]);
                card(g, rarity, tag, x, y, CARD_W, CARD_H);
                item(g, icon, x + CARD_W / 2, y + CARD_H * 41 / 100, 2.4F);
                String key = boost != null ? "boost.repalamod." + boost.id() : "goods.repalamod." + goods.name().toLowerCase();
                name = Component.translatable(key);
                text = Component.translatable(key + ".info");
                color = affordable(i) ? rarity.color : PaladiumGui.MUTED;
            }
            int line = y + CARD_H + 5;
            PaladiumGui.centeredLabel(g, name, x + CARD_W / 2.0F, line, color);
            for (FormattedCharSequence part : font.split(text, CARD_W)) {
                line += 10;
                g.drawString(font, part, x + (CARD_W - font.width(part)) / 2, line + 1, 0xFFC8C8D0, false);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    /** {@code tag} covers the word printed on the picture. */
    static void card(GuiGraphics g, Rarity rarity, Component tag, int x, int y, int w, int h) {
        ExpeditionClient.sprite(g, "card_" + rarity.id(), x, y, w, h);
        int half = Math.min(w / 2 - 12, Math.max(w / 7, PaladiumGui.labelWidth(tag) / 2 + 5)), middle = y + Math.round(h * 0.755F);
        g.fill(x + w / 2 - half, middle - 7, x + w / 2 + half, middle + 6, rarity.color);
        PaladiumGui.centeredLabel(g, tag, x + w / 2.0F, middle - 2, PaladiumGui.WHITE);
    }

    static void item(GuiGraphics g, ItemStack stack, int centerX, int centerY, float scale) {
        g.pose().pushPose();
        g.pose().translate(centerX, centerY, 0);
        g.pose().scale(scale, scale, 1.0F);
        g.renderItem(stack, -8, -8);
        g.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int i = button == 0 ? at(mouseX, mouseY) : -1;
        if (i < 0 || !affordable(i)) return super.mouseClicked(mouseX, mouseY, button);
        ExpeditionClient.click();
        RepalamodMod.PACKET_HANDLER.sendToServer(new Pick(offer.kind(), i));
        if (offer.kind() != OfferKind.SHOP) onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
