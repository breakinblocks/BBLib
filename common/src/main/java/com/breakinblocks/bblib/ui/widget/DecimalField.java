package com.breakinblocks.bblib.ui.widget;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.function.DoubleConsumer;
import java.util.regex.Pattern;

public class DecimalField extends TextField {
    private static final Pattern PARTIAL = Pattern.compile("-?\\d*(\\.\\d*)?");

    private double min = -Double.MAX_VALUE;
    private double max = Double.MAX_VALUE;
    private double step = 1;
    private int places = -1;
    private boolean snapping;

    public DecimalField() {
        filter(s -> PARTIAL.matcher(s).matches());
        onScroll((text, up) -> Optional.of(format(clamp(doubleValue() + (up ? step : -step)))));
    }

    public DecimalField range(double min, double max) {
        this.min = Math.min(min, max);
        this.max = Math.max(min, max);
        if (!snapping) snap(true);
        return this;
    }

    public DecimalField step(double step) {
        this.step = step > 0 ? step : 1;
        return this;
    }

    public DecimalField places(int places) {
        this.places = places;
        return this;
    }

    public DecimalField onValue(DoubleConsumer consumer) {
        responder(s -> consumer.accept(doubleValue()));
        return this;
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    public double step() {
        return step;
    }

    private double clamp(double v) {
        return Math.max(min, Math.min(max, v));
    }

    @Nullable
    private static Double parse(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public double doubleValue() {
        Double parsed = parse(value());
        return clamp(parsed == null ? 0 : parsed);
    }

    public void setValue(double v) {
        setValue(format(clamp(v)));
    }

    public String format(double v) {
        BigDecimal decimal = BigDecimal.valueOf(v);
        if (places >= 0) return decimal.setScale(places, RoundingMode.HALF_UP).toPlainString();
        String plain = decimal.stripTrailingZeros().toPlainString();
        return plain.equals("-0") ? "0" : plain;
    }

    @Override
    @Nullable
    public Component validationError() {
        Double parsed = parse(value());
        if (parsed != null && (parsed < min || parsed > max)) {
            if (min == -Double.MAX_VALUE) return Component.translatable("bblib.validation.max", format(max));
            if (max == Double.MAX_VALUE) return Component.translatable("bblib.validation.min", format(min));
            return Component.translatable("bblib.validation.range", format(min), format(max));
        }
        return super.validationError();
    }

    @Override
    public void commit() {
        snap(true);
        super.commit();
    }

    @Override
    protected boolean onEnter() {
        snap(true);
        return super.onEnter();
    }

    @Override
    protected void onChanged() {
        if (snapping) return;
        snap(false);
    }

    private boolean snapsWhileTyping(double v) {
        return (v > max && v > 0) || (v < min && v < 0);
    }

    private void snap(boolean force) {
        Double parsed = parse(value());
        if (parsed == null) return;
        double clamped = clamp(parsed);
        if (parsed == clamped) return;
        if (!force && !snapsWhileTyping(parsed)) return;
        snapping = true;
        try {
            replaceText(format(clamped));
        } finally {
            snapping = false;
        }
    }
}
