package com.breakinblocks.bblib.examples;

public final class MachineSettings {
    public enum RedstoneMode {
        IGNORED,
        HIGH,
        LOW,
        PULSE
    }

    public String label = "Grinder";
    public int radius = 8;
    public int minY = 0;
    public int maxY = 64;
    public boolean particles = true;
    public RedstoneMode redstone = RedstoneMode.IGNORED;
    public double volume = 0.5;

    public MachineSettings copy() {
        MachineSettings copy = new MachineSettings();
        copy.apply(this);
        return copy;
    }

    public void apply(MachineSettings other) {
        label = other.label;
        radius = other.radius;
        minY = other.minY;
        maxY = other.maxY;
        particles = other.particles;
        redstone = other.redstone;
        volume = other.volume;
    }
}
