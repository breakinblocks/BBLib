package com.breakinblocks.bblib.ui.form;

import com.breakinblocks.bblib.ui.core.Validatable;
import com.breakinblocks.bblib.ui.core.Validator;
import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.widget.Button;
import com.breakinblocks.bblib.ui.widget.Checkbox;
import com.breakinblocks.bblib.ui.widget.CycleButton;
import com.breakinblocks.bblib.ui.widget.DecimalField;
import com.breakinblocks.bblib.ui.widget.Dropdown;
import com.breakinblocks.bblib.ui.widget.IntField;
import com.breakinblocks.bblib.ui.widget.Slider;
import com.breakinblocks.bblib.ui.widget.TextArea;
import com.breakinblocks.bblib.ui.widget.TextField;
import com.breakinblocks.bblib.ui.widget.ToggleButton;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class Binder {
    private static final class Binding<T> {
        private final Widget widget;
        private final Supplier<T> read;
        private final Consumer<T> write;
        private final Supplier<T> getter;
        private final Consumer<T> setter;
        @Nullable
        private T baseline;

        private Binding(Widget widget, Supplier<T> read, Consumer<T> write, Supplier<T> getter, Consumer<T> setter) {
            this.widget = widget;
            this.read = read;
            this.write = write;
            this.getter = getter;
            this.setter = setter;
        }

        private void load() {
            write.accept(getter.get());
            baseline = read.get();
        }

        private boolean isDirty() {
            return !Objects.equals(read.get(), baseline);
        }

        private void apply() {
            T value = read.get();
            setter.accept(value);
            baseline = value;
        }
    }

    private final List<Binding<?>> bindings = new ArrayList<>();
    @Nullable
    private Validator<Binder> check;
    @Nullable
    private Runnable onApply;
    @Nullable
    private Runnable onReset;

    public <T> Binder bind(Widget widget, Supplier<T> read, Consumer<T> write, Supplier<T> getter, Consumer<T> setter) {
        bindings.add(new Binding<>(widget, read, write, getter, setter));
        return this;
    }

    public Binder text(TextField field, Supplier<String> getter, Consumer<String> setter) {
        return bind(field, field::value, v -> field.setValue(v == null ? "" : v), getter, setter);
    }

    public Binder text(TextArea area, Supplier<String> getter, Consumer<String> setter) {
        return bind(area, area::value, v -> area.setValue(v == null ? "" : v), getter, setter);
    }

    public Binder integer(IntField field, IntSupplier getter, IntConsumer setter) {
        return this.<Integer>bind(field, field::intValue, field::setValue, getter::getAsInt, setter::accept);
    }

    public Binder decimal(DecimalField field, DoubleSupplier getter, DoubleConsumer setter) {
        return this.<Double>bind(field, field::doubleValue, field::setValue, getter::getAsDouble, setter::accept);
    }

    public Binder checkbox(Checkbox box, BooleanSupplier getter, Consumer<Boolean> setter) {
        return this.<Boolean>bind(box, box::isChecked, box::setChecked, getter::getAsBoolean, setter);
    }

    public Binder toggle(ToggleButton button, BooleanSupplier getter, Consumer<Boolean> setter) {
        return this.<Boolean>bind(button, button::isOn, button::setOn, getter::getAsBoolean, setter);
    }

    public <T> Binder dropdown(Dropdown<T> dropdown, Supplier<T> getter, Consumer<T> setter) {
        return bind(dropdown, dropdown::value, dropdown::setValue, getter, setter);
    }

    public <T> Binder cycle(CycleButton<T> button, Supplier<T> getter, Consumer<T> setter) {
        return bind(button, button::value, button::setValue, getter, setter);
    }

    public Binder slider(Slider slider, DoubleSupplier getter, DoubleConsumer setter) {
        return this.<Double>bind(slider, slider::value, slider::setValue, getter::getAsDouble, setter::accept);
    }

    public Binder validWhen(@Nullable BooleanSupplier condition, Component message) {
        this.check = condition == null ? null : binder -> condition.getAsBoolean() ? null : message;
        return this;
    }

    public Binder validation(@Nullable Supplier<Component> check) {
        this.check = check == null ? null : binder -> check.get();
        return this;
    }

    public Binder onApply(@Nullable Runnable action) {
        this.onApply = action;
        return this;
    }

    public Binder onReset(@Nullable Runnable action) {
        this.onReset = action;
        return this;
    }

    public Binder load() {
        for (Binding<?> binding : bindings) {
            binding.load();
        }
        return this;
    }

    public void reset() {
        load();
        if (onReset != null) onReset.run();
    }

    public boolean apply() {
        if (!isValid()) return false;
        for (Binding<?> binding : bindings) {
            binding.apply();
        }
        if (onApply != null) onApply.run();
        return true;
    }

    public boolean isDirty() {
        for (Binding<?> binding : bindings) {
            if (binding.isDirty()) return true;
        }
        return false;
    }

    public boolean isDirty(Widget widget) {
        for (Binding<?> binding : bindings) {
            if (binding.widget == widget) return binding.isDirty();
        }
        return false;
    }

    @Nullable
    public Component validationError() {
        Component fallback = null;
        for (Binding<?> binding : bindings) {
            if (!(binding.widget instanceof Validatable validatable) || !binding.widget.isVisible() || !binding.widget.isEnabled()) continue;
            Component error = Validator.check(w -> validatable.validationError(), binding.widget);
            if (Validator.hasMessage(error)) return error;
            if (error != null && fallback == null) fallback = error;
        }
        Component error = Validator.check(check, this);
        return error != null ? error : fallback;
    }

    public boolean isValid() {
        return validationError() == null;
    }

    public Button applyButton() {
        return applyButton(Component.translatable("gui.bblib.apply"));
    }

    public Button applyButton(Component label) {
        return new Button(label, this::apply).enabledWhen(() -> isDirty() && isValid())
                .tooltip(() -> Validator.withError(List.of(), validationError()));
    }

    public Button resetButton() {
        return resetButton(Component.translatable("gui.bblib.reset"));
    }

    public Button resetButton(Component label) {
        return new Button(label, this::reset).enabledWhen(this::isDirty);
    }

    public List<Widget> widgets() {
        List<Widget> out = new ArrayList<>(bindings.size());
        for (Binding<?> binding : bindings) {
            out.add(binding.widget);
        }
        return Collections.unmodifiableList(out);
    }
}
