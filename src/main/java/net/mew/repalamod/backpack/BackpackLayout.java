package net.mew.repalamod.backpack;

public final class BackpackLayout {
    public static final int RING_SLOTS_PER_LINE = 5;

    public final int storage, ringLines, ringCount, columns, rows;
    public final int width, height, storageX, ringX, invX, invLabelY;

    public BackpackLayout(int storage, int ringLines) {
        this.storage = storage;
        this.ringLines = ringLines;
        this.ringCount = ringLines * RING_SLOTS_PER_LINE;
        this.columns = storage <= 54 ? 9 : (int) Math.ceil(storage / 6.0);
        this.rows = (storage + columns - 1) / columns;
        int block = columns * 18 + (ringLines > 0 ? 4 + ringLines * 18 : 0);
        this.width = Math.max(176, block + 14);
        this.height = 114 + rows * 18;
        this.storageX = (width - block) / 2;
        this.ringX = storageX + columns * 18 + 4;
        this.invX = storageX + (columns * 18 - 162) / 2;
        this.invLabelY = 20 + rows * 18;
    }

    public int storageSlotX(int i) { return storageX + 1 + (i % columns) * 18; }
    public int storageSlotY(int i) { return 18 + (i / columns) * 18; }
    public int ringSlotX(int i) { return ringX + 1 + (i / RING_SLOTS_PER_LINE) * 18; }
    public int ringSlotY(int i) { return 18 + (i % RING_SLOTS_PER_LINE) * 18; }
    public int invSlotX(int col) { return invX + 1 + col * 18; }
    public int invSlotY(int row) { return 31 + rows * 18 + row * 18; }
    public int hotbarY() { return 89 + rows * 18; }
}