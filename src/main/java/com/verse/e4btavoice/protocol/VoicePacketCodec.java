package com.verse.e4btavoice.protocol;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.UUID;

/** Versioned, bounded wire format for unreliable Steam voice frames. */
public final class VoicePacketCodec {
    public static final int PROTOCOL_VERSION = 1;
    public static final int MAX_COMPRESSED_BYTES = 1050;
    private static final int MAGIC = 0x45345643; // E4VC
    private static final int HEADER_BYTES = 4 + 1 + 4 + 8 + 1 + 16 + 4 + 12 + 2;
    public static final int MAX_PACKET_BYTES = HEADER_BYTES + MAX_COMPRESSED_BYTES;

    private VoicePacketCodec() {}

    public static byte[] encode(VoiceFrame frame) {
        byte[] audio = frame.compressedAudio();
        ByteBuffer buffer = ByteBuffer.allocate(HEADER_BYTES + audio.length).order(ByteOrder.BIG_ENDIAN);
        buffer.putInt(MAGIC);
        buffer.put((byte) PROTOCOL_VERSION);
        buffer.putInt(frame.sequence());
        buffer.putLong(frame.capturedAtMillis());
        buffer.put((byte) frame.mode().wireId());
        buffer.putLong(frame.speakerId().getMostSignificantBits());
        buffer.putLong(frame.speakerId().getLeastSignificantBits());
        buffer.putInt(frame.dimension());
        buffer.putFloat(frame.x()).putFloat(frame.y()).putFloat(frame.z());
        buffer.putShort((short) audio.length);
        buffer.put(audio);
        return buffer.array();
    }

    public static VoiceFrame decode(byte[] packet) {
        if (packet == null || packet.length < HEADER_BYTES || packet.length > HEADER_BYTES + MAX_COMPRESSED_BYTES) {
            throw new IllegalArgumentException("Invalid voice packet size");
        }
        ByteBuffer buffer = ByteBuffer.wrap(packet).order(ByteOrder.BIG_ENDIAN);
        if (buffer.getInt() != MAGIC) throw new IllegalArgumentException("Invalid voice packet magic");
        int version = Byte.toUnsignedInt(buffer.get());
        if (version != PROTOCOL_VERSION) throw new IllegalArgumentException("Unsupported voice protocol: " + version);
        int sequence = buffer.getInt();
        long timestamp = buffer.getLong();
        VoiceMode mode = VoiceMode.fromWireId(Byte.toUnsignedInt(buffer.get()));
        UUID speakerId = new UUID(buffer.getLong(), buffer.getLong());
        int dimension = buffer.getInt();
        float x = buffer.getFloat(), y = buffer.getFloat(), z = buffer.getFloat();
        int length = Short.toUnsignedInt(buffer.getShort());
        if (length == 0 || length != buffer.remaining()) throw new IllegalArgumentException("Invalid voice payload length");
        byte[] audio = new byte[length];
        buffer.get(audio);
        return new VoiceFrame(sequence, timestamp, mode, speakerId, dimension, x, y, z, audio);
    }
}
