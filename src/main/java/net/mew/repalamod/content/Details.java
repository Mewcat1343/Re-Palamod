package net.mew.repalamod.content;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * What an item does, in one or two lines, hidden until the player holds the key of the details. An item only needs a text
 * named after it ("item.repalamod.grapple.info"); a line that depends on the stack is marked with {@link #line}.
 */
public final class Details {
    private static final String MARK = "repalamod:details";

    private Details() {}

    public static Component line(String key, Object... values) {
        return Component.translatable(key, values).withStyle(style -> style.withColor(ChatFormatting.GRAY).withInsertion(MARK));
    }

    public static boolean isLine(Component line) {
        return MARK.equals(line.getStyle().getInsertion());
    }
}
