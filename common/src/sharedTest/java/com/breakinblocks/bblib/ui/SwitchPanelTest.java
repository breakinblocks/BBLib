package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.core.Widget;
import com.breakinblocks.bblib.ui.form.EditorRegistry;
import com.breakinblocks.bblib.ui.widget.Label;
import com.breakinblocks.bblib.ui.widget.SwitchPanel;
import com.breakinblocks.bblib.ui.widget.TextField;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class SwitchPanelTest {
    private interface Shape {
    }

    private record Circle(int radius) implements Shape {
    }

    private record Square(int side) implements Shape {
    }

    private static class Animal {
    }

    private static class Dog extends Animal {
    }

    private interface Named {
    }

    private record Tag(String name) implements Named {
    }

    @Test
    void rebuildsOnlyWhenTheValueChanges() {
        AtomicReference<String> value = new AtomicReference<>("a");
        AtomicInteger builds = new AtomicInteger();
        SwitchPanel<String> panel = new SwitchPanel<>(value::get, v -> {
            builds.incrementAndGet();
            return new TextField();
        });
        assertTrue(panel.sync());
        assertFalse(panel.sync());
        assertEquals(1, builds.get());
        Widget first = panel.content();
        value.set("b");
        assertTrue(panel.sync());
        assertEquals(2, builds.get());
        assertNotSame(first, panel.content());
        assertEquals("b", panel.shown());
        assertEquals(1, panel.children().size());
    }

    @Test
    void nullShowsTheEmptyText() {
        AtomicReference<String> value = new AtomicReference<>(null);
        SwitchPanel<String> panel = new SwitchPanel<String>(value::get, v -> new TextField()).emptyText(Component.literal("Select something"));
        panel.sync();
        assertNull(panel.content());
        assertEquals(1, panel.children().size());
        assertTrue(panel.children().get(0) instanceof Label);
        value.set("x");
        panel.sync();
        assertTrue(panel.content() instanceof TextField);
    }

    @Test
    void customEqualityAvoidsRebuildsForEqualValues() {
        AtomicReference<String> value = new AtomicReference<>(new String("same"));
        AtomicInteger builds = new AtomicInteger();
        SwitchPanel<String> panel = new SwitchPanel<String>(value::get, v -> {
            builds.incrementAndGet();
            return new TextField();
        }).sameWhen(String::equals);
        panel.sync();
        value.set(new String("same"));
        panel.sync();
        assertEquals(1, builds.get());
    }

    @Test
    void registryPicksTheMostSpecificClass() {
        Label animal = new Label(Component.literal("animal"));
        Label dog = new Label(Component.literal("dog"));
        EditorRegistry<Object> registry = new EditorRegistry<>()
                .register(Animal.class, a -> animal)
                .register(Dog.class, d -> dog);
        assertSame(dog, registry.create(new Dog()));
        assertSame(animal, registry.create(new Animal()));
        assertNull(registry.create("unregistered"));
        assertFalse(registry.supports("unregistered"));
    }

    @Test
    void registryFindsInterfacesRulesAndFallback() {
        Label shape = new Label(Component.literal("shape"));
        Label big = new Label(Component.literal("big"));
        Label other = new Label(Component.literal("other"));
        EditorRegistry<Object> registry = new EditorRegistry<>()
                .register(Shape.class, s -> shape)
                .when(o -> o instanceof Circle c && c.radius() > 10, o -> big)
                .fallback(o -> other);
        assertSame(shape, registry.create(new Square(2)));
        assertSame(shape, registry.create(new Circle(3)));
        assertSame(big, registry.create(new Circle(30)));
        assertSame(other, registry.create(new Tag("x")));
        assertNull(registry.create(null));
    }

    @Test
    void switchPanelAndRegistryWorkTogether() {
        AtomicReference<Object> selected = new AtomicReference<>(new Circle(1));
        EditorRegistry<Object> registry = new EditorRegistry<>()
                .register(Circle.class, c -> new Label(Component.literal("circle " + c.radius())))
                .register(Square.class, s -> new TextField());
        SwitchPanel<Object> panel = new SwitchPanel<>(selected::get, registry::create);
        panel.sync();
        assertTrue(panel.content() instanceof Label);
        selected.set(new Square(4));
        panel.sync();
        assertTrue(panel.content() instanceof TextField);
    }
}
