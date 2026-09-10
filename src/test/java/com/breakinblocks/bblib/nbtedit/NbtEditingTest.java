package com.breakinblocks.bblib.nbtedit;

import com.breakinblocks.bblib.ui.widget.TextField;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.UUIDUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class NbtEditingTest {
    @AfterEach
    void clearSessions() {
        NbtEditSessions.clearAll();
    }

    @Test
    void stringRoundTripsThroughTextFieldWithoutFilteringOrTruncation() {
        String original = "a".repeat(4096) + "\n\r\t\u0000\u001f\u007f\u00a7c" + "\\n\\u1234\"'" + "\ud83d\ude00\ud800";
        TextField field = NbtStringEditor.field();
        field.setValue(NbtStringEditor.encode(original));
        assertTrue(field.isValid());
        assertEquals(original, NbtStringEditor.decode(field.value()));
    }

    @Test
    void allUtf16CharactersRoundTrip() {
        for (int c = 0; c <= Character.MAX_VALUE; c++) {
            String value = Character.toString((char) c);
            String encoded = NbtStringEditor.encode(value);
            assertEquals(encoded, net.minecraft.util.StringUtil.filterText(encoded));
            assertEquals(value, NbtStringEditor.decode(encoded));
        }
    }

    @Test
    void invalidEscapesAreRejected() {
        for (String text : new String[]{"\\", "\\q", "\\u123", "\\uGGGG"}) {
            assertNull(NbtStringEditor.decode(text));
            assertFalse(NbtStringEditor.isValid(text));
        }
    }

    @Test
    void stringValidationMatchesNbtModifiedUtfLimit() throws Exception {
        String[] limits = {"a".repeat(65535), "\u0000".repeat(32767) + "a", "\u0800".repeat(21845)};
        for (String value : limits) {
            assertTrue(NbtStringEditor.isValid(NbtStringEditor.encode(value)));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            new DataOutputStream(bytes).writeUTF(value);
            assertEquals(65537, bytes.size());
            assertFalse(NbtStringEditor.isValid(NbtStringEditor.encode(value + "a")));
        }
    }

    @Test
    void sessionRejectsChangedDimensionAndIdentityWithoutConsumingValidResponse() {
        UUID player = UUID.randomUUID();
        CompoundTag info = new CompoundTag();
        info.putString("dimension", "minecraft:overworld");
        info.store("id", UUIDUtil.CODEC, UUID.randomUUID());
        NbtEditSessions.put(player, info);
        CompoundTag wrong = info.copy();
        wrong.putString("dimension", "minecraft:the_nether");
        assertFalse(NbtEditSessions.consume(player, wrong));
        wrong = info.copy();
        wrong.store("id", UUIDUtil.CODEC, UUID.randomUUID());
        assertFalse(NbtEditSessions.consume(player, wrong));
        assertTrue(NbtEditSessions.consume(player, info));
        assertFalse(NbtEditSessions.consume(player, info));
    }

    @Test
    void replacingTargetInvalidatesOpenSession() {
        UUID player = UUID.randomUUID();
        CompoundTag info = new CompoundTag();
        AtomicBoolean sameBlockEntity = new AtomicBoolean(true);
        NbtEditSessions.put(player, info, sameBlockEntity::get);
        sameBlockEntity.set(false);
        assertFalse(NbtEditSessions.consume(player, info));
        assertNull(NbtEditSessions.get(player));
    }

    @Test
    void sessionMetadataIsIsolatedFromCallerMutations() {
        UUID player = UUID.randomUUID();
        CompoundTag info = new CompoundTag();
        info.putString("dimension", "minecraft:overworld");
        NbtEditSessions.put(player, info);
        CompoundTag expected = info.copy();
        info.putString("dimension", "minecraft:the_end");
        NbtEditSessions.get(player).putString("dimension", "minecraft:the_nether");
        assertTrue(NbtEditSessions.consume(player, expected));
    }
}
