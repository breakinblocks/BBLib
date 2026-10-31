package com.breakinblocks.bblib.examples;

import com.breakinblocks.bblib.fluid.FluidStack;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;

public interface Grinder {
    enum Mode {
        DUST,
        GRAVEL,
        SAND
    }

    Container items();

    float progress();

    int energy();

    int energyCapacity();

    FluidStack lubricant();

    Mode mode();

    void setMode(Mode mode);

    boolean isRunning();

    void setRunning(boolean running);

    void setCustomName(String name);

    boolean stillValid(Player player);
}
