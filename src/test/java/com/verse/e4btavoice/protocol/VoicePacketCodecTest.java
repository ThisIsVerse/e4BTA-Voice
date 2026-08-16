package com.verse.e4btavoice.protocol;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;

class VoicePacketCodecTest {
    @Test
    void roundTripsVoiceFrames() {
        VoiceFrame original = new VoiceFrame(42, 123456L, VoiceMode.WHISPER,
                UUID.fromString("12345678-1234-5678-1234-567812345678"), 0, 1, 2, 3,
                new byte[]{1, 2, 3, 4});
        VoiceFrame decoded = VoicePacketCodec.decode(VoicePacketCodec.encode(original));
        assertEquals(original.sequence(), decoded.sequence());
        assertEquals(original.capturedAtMillis(), decoded.capturedAtMillis());
        assertEquals(original.mode(), decoded.mode());
        assertEquals(original.speakerId(), decoded.speakerId());
        assertEquals(original.dimension(), decoded.dimension());
        assertArrayEquals(original.compressedAudio(), decoded.compressedAudio());
    }

    @Test
    void rejectsTruncatedPackets() {
        assertThrows(IllegalArgumentException.class, () -> VoicePacketCodec.decode(new byte[5]));
    }

    @Test
    void protectsFrameAudioFromMutation() {
        byte[] input = {7, 8};
        VoiceFrame frame = new VoiceFrame(1, 1, VoiceMode.NORMAL, new UUID(0, 1), 0, 0, 0, 0, input);
        input[0] = 0;
        assertArrayEquals(new byte[]{7, 8}, frame.compressedAudio());
    }
}
