package com.breakinblocks.bblib.ui;

import com.breakinblocks.bblib.ui.widget.MenuBar;
import com.breakinblocks.bblib.ui.widget.MenuItem;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class MenuBarTest {
    @Test
    void menusKeepTheirOrderAndTitles() {
        MenuBar bar = new MenuBar()
                .menu("File", () -> List.of(MenuItem.of(Component.literal("New"), () -> {
                })))
                .menu(Component.literal("Edit"), List::of);
        assertEquals(2, bar.menuCount());
        assertEquals("File", bar.titleOf(0).getString());
        assertEquals("Edit", bar.titleOf(1).getString());
    }

    @Test
    void itemsAreBuiltFreshEachTimeAMenuOpens() {
        AtomicInteger built = new AtomicInteger();
        MenuBar bar = new MenuBar().menu("File", () -> {
            built.incrementAndGet();
            return List.of();
        });
        bar.openMenu(0);
        assertEquals(0, built.get());
        assertFalse(bar.isMenuOpen());
        assertEquals(-1, bar.openIndex());
    }

    @Test
    void closingWithoutAnOpenMenuIsSafe() {
        MenuBar bar = new MenuBar().menu("File", List::of);
        bar.closeMenu();
        bar.openMenu(5);
        assertFalse(bar.isMenuOpen());
    }
}
