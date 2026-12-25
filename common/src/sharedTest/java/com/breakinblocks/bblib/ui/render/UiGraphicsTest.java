package com.breakinblocks.bblib.ui.render;

import com.breakinblocks.bblib.ui.color.Themes;
import com.breakinblocks.bblib.ui.core.Panel;
import com.breakinblocks.bblib.ui.geom.Rect;
import net.minecraft.client.gui.Font;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiGraphicsTest {
    @Test
    void deeplyNestedPanelsPreserveTheCallersPoseAndStack() {
        Matrix3x2fStack pose = new Matrix3x2fStack(16);
        pose.pushMatrix().translate(7, 11).rotate(0.25f);
        Matrix3x2f original = new Matrix3x2f(pose);
        UiGraphics graphics = new UiGraphics(null, pose, new Font(null), Themes.DARK, 68, 104, 0f);

        Panel root = new Panel(new Rect(2, 4, 200, 200)).scale(2f);
        Panel parent = root;
        for (int i = 0; i < 16; i++) {
            int size = 96 - 4 * i;
            parent = parent.add(new Panel(new Rect(2, 3, size, size)));
        }
        parent.background((panel, g) -> {
            assertEquals(66, g.toAbsX(0));
            assertEquals(100, g.toAbsY(0));
            assertEquals(1, g.localMouseX());
            assertEquals(2, g.localMouseY());
            assertEquals(2f, g.currentScale());
            Matrix3x2f expected = new Matrix3x2f(original).translate(66, 100).scale(2f);
            assertTrue(expected.equals(pose, 0.0001f));
            pose.pushMatrix().rotate(0.5f);
            pose.popMatrix();
        });

        root.render(graphics);

        assertTrue(original.equals(pose, 0f));
        assertEquals(0, graphics.toAbsX(0));
        assertEquals(0, graphics.toAbsY(0));
        assertEquals(1f, graphics.currentScale());
        assertThrows(IllegalStateException.class, graphics::popTransform);
        pose.popMatrix();
        assertTrue(new Matrix3x2f().equals(pose, 0f));
    }
}
