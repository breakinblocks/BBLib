package com.breakinblocks.bblib.examples;

import com.breakinblocks.bblib.fluid.FluidStack;
import com.breakinblocks.bblib.menu.ButtonIds;
import com.breakinblocks.bblib.menu.MenuSync;
import com.breakinblocks.bblib.net.UiActionHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class GrinderMenu extends AbstractContainerMenu implements UiActionHandler {
    public static final int TANK_CAPACITY = 8000;
    public static final int ACTION_RENAME = 1;
    public static final int MAX_NAME_LENGTH = 32;

    private static final ButtonIds BUTTONS = new ButtonIds();
    public static final int TOGGLE = BUTTONS.next();
    public static final ButtonIds.Range MODE = BUTTONS.range(Grinder.Mode.class);

    @Nullable
    private final Grinder grinder;
    private final MenuSync.FloatValue progress;
    private final MenuSync.IntValue energy;
    private final MenuSync.IntValue capacity;
    private final MenuSync.FluidValue lubricant;
    private final MenuSync.EnumValue<Grinder.Mode> mode;
    private final MenuSync.BoolValue running;

    public GrinderMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public GrinderMenu(int id, Inventory inventory, @Nullable Grinder grinder) {
        super(ExampleMenus.GRINDER.get(), id);
        this.grinder = grinder;

        MenuSync sync = MenuSync.forSide(inventory.player.level().isClientSide());
        progress = sync.addFraction(() -> grinder.progress());
        energy = sync.addInt(() -> grinder.energy());
        capacity = sync.addInt(() -> grinder.energyCapacity());
        lubricant = sync.addFluid(() -> grinder.lubricant());
        mode = sync.addEnum(Grinder.Mode.class, () -> grinder.mode());
        running = sync.addBool(() -> grinder.isRunning());
        addDataSlots(sync.data());

        Container items = grinder != null ? grinder.items() : new SimpleContainer(2);
        addSlot(new Slot(items, 0, 44, 35, Slot.Section.INPUT));
        addSlot(new Slot(items, 1, 116, 35, Slot.Section.RESULT));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 162, Slot.Section.HOTBAR));
        }
    }

    public float progress() {
        return progress.get();
    }

    public int energy() {
        return energy.get();
    }

    public float energyFraction() {
        int max = capacity.get();
        return max <= 0 ? 0f : energy.get() / (float) max;
    }

    public FluidStack lubricant() {
        return lubricant.get();
    }

    public Grinder.Mode mode() {
        Grinder.Mode current = mode.get();
        return current == null ? Grinder.Mode.DUST : current;
    }

    public boolean isRunning() {
        return running.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (grinder == null) return false;
        if (id == TOGGLE) {
            grinder.setRunning(!grinder.isRunning());
            return true;
        }
        if (MODE.contains(id)) {
            grinder.setMode(MODE.decode(id, Grinder.Mode.class));
            return true;
        }
        return false;
    }

    @Override
    public boolean handleUiAction(ServerPlayer player, int action, int value, String text) {
        if (grinder == null || action != ACTION_RENAME) return false;
        String name = text.strip();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) return false;
        grinder.setCustomName(name);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return grinder == null || grinder.stillValid(player);
    }
}
