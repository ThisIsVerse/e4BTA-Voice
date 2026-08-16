package com.verse.e4btavoice.protocol;

public enum VoiceMode {
    WHISPER(0), NORMAL(1), SHOUT(2), GROUP(3);

    private final int wireId;

    VoiceMode(int wireId) {
        this.wireId = wireId;
    }

    public int wireId() {
        return wireId;
    }

    static VoiceMode fromWireId(int id) {
        for (VoiceMode mode : values()) {
            if (mode.wireId == id) return mode;
        }
        throw new IllegalArgumentException("Unknown voice mode: " + id);
    }
}
