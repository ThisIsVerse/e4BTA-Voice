package com.verse.e4btavoice.audio;

import com.verse.e4btavoice.protocol.VoiceFrame;
import com.verse.e4btavoice.protocol.VoiceMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;

class VoiceJitterBufferTest {
    @Test
    void reordersAndRejectsAlreadyPlayedFrames() {
        VoiceJitterBuffer buffer = new VoiceJitterBuffer(4);
        assertTrue(buffer.offer(frame(2)));
        assertTrue(buffer.offer(frame(1)));
        assertEquals(1, buffer.poll().sequence());
        assertFalse(buffer.offer(frame(1)));
        assertEquals(2, buffer.poll().sequence());
    }

    private static VoiceFrame frame(int sequence) {
        return new VoiceFrame(sequence, sequence, VoiceMode.NORMAL, new UUID(0, 1), 0, 0, 0, 0, new byte[]{1});
    }
}
