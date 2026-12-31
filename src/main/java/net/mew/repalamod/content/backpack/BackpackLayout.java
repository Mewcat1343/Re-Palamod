package net.mew.repalamod.content.backpack;

/** Window of a backpack, sized by what it holds. The biggest one is 237 pixels high: a small screen shows 240. */
public final class BackpackLayout {
    public static final int RING_SLOTS_PER_LINE = 5;
    private static final int MIN_WIDTH = 200, MARGIN = 14, STORAGE_Y = 35;

    public final int storage, ringLines, ringCount, columns, rows;
    public final int width, height, storageX, ringX, invX;

    public BackpackLayout(int storage, int ringLines) {
        this.storage = storage;
        this.ringLines = ringLines;
        this.ringCount = ringLines * RING_SLOTS_PER_LINE;
        this.columns = storage <= 54 ? 9 : (int) Math.ceil(storage / 6.0);
        this.rows = (storage + columns - 1) / columns;
        int block = columns * 18 + (ringLines > 0 ? 4 + ringLines * 18 : 0);
        this.width = Math.max(MIN_WIDTH, block + 2 * MARGIN);
        this.height = STORAGE_Y + 94 + rows * 18;
        this.storageX = (width - block) / 2;
        this.ringX = storageX + columns * 18 + 4;
        this.invX = storageX + (columns * 18 - 162) / 2;
    }

    public int storageSlotX(int i) { return storageX + 1 + (i % columns) * 18; }
    public int storageSlotY(int i) { return STORAGE_Y + (i / columns) * 18; }
    public int ringSlotX(int i) { return ringX + 1 + (i / RING_SLOTS_PER_LINE) * 18; }
    public int ringSlotY(int i) { return STORAGE_Y + (i % RING_SLOTS_PER_LINE) * 18; }
    public int invSlotX(int col) { return invX + 1 + col * 18; }
    public int invSlotY(int row) { return STORAGE_Y + 6 + rows * 18 + row * 18; }
    public int hotbarY() { return invSlotY(3) + 4; }
}
