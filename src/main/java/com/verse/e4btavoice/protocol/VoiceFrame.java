package com.verse.e4btavoice.protocol;

import java.util.Arrays;
import java.util.UUID;

public record VoiceFrame(int sequence, long capturedAtMillis, VoiceMode mode, UUID speakerId,
                         int dimension, float x, float y, float z, byte[] compressedAudio) {
    public VoiceFrame {
        if (sequence < 0) throw new IllegalArgumentException("sequence must be non-negative");
        if (capturedAtMillis < 0) throw new IllegalArgumentException("capture time must be non-negative");
        if (mode == null) throw new NullPointerException("mode");
        if (speakerId == null) throw new NullPointerException("speakerId");
        if (compressedAudio == null || compressedAudio.length == 0) {
            throw new IllegalArgumentException("voice frame must contain audio");
        }
        if (compressedAudio.length > VoicePacketCodec.MAX_COMPRESSED_BYTES) {
            throw new IllegalArgumentException("voice frame exceeds transport limit");
        }
        compressedAudio = Arrays.copyOf(compressedAudio, compressedAudio.length);
    }

    @Override
    public byte[] compressedAudio() {
        return Arrays.copyOf(compressedAudio, compressedAudio.length);
    }
}
