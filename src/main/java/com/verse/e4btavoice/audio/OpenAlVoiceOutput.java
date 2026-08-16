package com.verse.e4btavoice.audio;

import com.verse.e4btavoice.E4BtaVoice;
import com.verse.e4btavoice.protocol.VoiceFrame;
import link.e4steam.steam.SteamVoiceApi;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Streams mono PCM into Minecraft's current OpenAL context using positional sources. */
public final class OpenAlVoiceOutput implements AutoCloseable {
    private static final int START_BUFFER_COUNT = 1;
    private static final int MAX_QUEUED_BUFFERS = 32;
    private static final long STALLED_SOURCE_RESET_MILLIS = 750L;
    private final Map<UUID, Speaker> speakers = new HashMap<>();
    private volatile float gain;
    private long openAlContext;

    public OpenAlVoiceOutput(int volumePercent) {
        gain = volumePercent / 100.0f;
        openAlContext = ALC10.alcGetCurrentContext();
    }

    public void setVolume(int volumePercent) { gain = volumePercent / 100.0f; }

    public boolean available() { return ALC10.alcGetCurrentContext() != 0L; }

    public void play(VoiceFrame frame, SteamVoiceApi.Pcm pcm, float range) {
        play(frame, pcm, range, 1.0f);
    }

    public void play(VoiceFrame frame, SteamVoiceApi.Pcm pcm, float range, float playerGain) {
        long context = ALC10.alcGetCurrentContext();
        if (pcm.samples().length == 0 || context == 0L) return;
        try {
            ensureCurrentContext(context);
            Speaker speaker = speakers.computeIfAbsent(frame.speakerId(), ignored -> new Speaker());
            speaker.cleanupProcessed();
            speaker.recoverIfStalled();
            if (speaker.buffers.size() >= MAX_QUEUED_BUFFERS) return;
            int buffer = AL10.alGenBuffers();
            ByteBuffer samples = ByteBuffer.allocateDirect(pcm.samples().length).put(pcm.samples());
            samples.flip();
            AL10.alBufferData(buffer, AL10.AL_FORMAT_MONO16, samples, pcm.sampleRate());
            AL10.alSourceQueueBuffers(speaker.source, buffer);
            speaker.buffers.add(buffer);
            AL10.alSource3f(speaker.source, AL10.AL_POSITION, frame.x(), frame.y(), frame.z());
            AL10.alSourcef(speaker.source, AL10.AL_GAIN, gain * Math.max(0.0f, Math.min(6.0f, playerGain)));
            AL10.alSourcef(speaker.source, AL10.AL_REFERENCE_DISTANCE, Math.max(1f, range * 0.15f));
            AL10.alSourcef(speaker.source, AL10.AL_MAX_DISTANCE, range);
            AL10.alSourcef(speaker.source, AL10.AL_ROLLOFF_FACTOR, 1.0f);
            int state = AL10.alGetSourcei(speaker.source, AL10.AL_SOURCE_STATE);
            if (state != AL10.AL_PLAYING && speaker.buffers.size() >= START_BUFFER_COUNT) {
                AL10.alSourcePlay(speaker.source);
                speaker.lastStartAttempt = System.currentTimeMillis();
            }
        } catch (Throwable throwable) {
            E4BtaVoice.LOGGER.warn("Could not play a proximity voice frame", throwable);
        }
    }

    public void tick() {
        long context = ALC10.alcGetCurrentContext();
        if (context == 0L) return;
        ensureCurrentContext(context);
        speakers.values().forEach(speaker -> {
            speaker.cleanupProcessed();
            speaker.recoverIfStalled();
        });
    }

    private void ensureCurrentContext(long context) {
        if (openAlContext == context) return;
        // Source names cannot be reused after Minecraft replaces the context.
        speakers.clear();
        openAlContext = context;
        E4BtaVoice.LOGGER.info("OpenAL context changed; rebuilt voice playback sources");
    }

    @Override
    public void close() {
        speakers.values().forEach(Speaker::close);
        speakers.clear();
    }

    private static final class Speaker {
        private final int source = AL10.alGenSources();
        private final ArrayDeque<Integer> buffers = new ArrayDeque<>();
        private long lastStartAttempt;

        private Speaker() { AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_FALSE); }

        private void cleanupProcessed() {
            int processed = AL10.alGetSourcei(source, AL10.AL_BUFFERS_PROCESSED);
            while (processed-- > 0 && !buffers.isEmpty()) {
                int buffer = AL10.alSourceUnqueueBuffers(source);
                buffers.remove(buffer);
                AL10.alDeleteBuffers(buffer);
            }
        }

        private void recoverIfStalled() {
            if (buffers.isEmpty()) return;
            int state = AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE);
            long now = System.currentTimeMillis();
            if (state != AL10.AL_PLAYING && buffers.size() >= START_BUFFER_COUNT
                    && now - lastStartAttempt >= STALLED_SOURCE_RESET_MILLIS) {
                AL10.alSourcePlay(source);
                lastStartAttempt = now;
            }
        }

        private void close() {
            AL10.alSourceStop(source);
            while (!buffers.isEmpty()) {
                int buffer = AL10.alSourceUnqueueBuffers(source);
                buffers.remove(buffer);
                AL10.alDeleteBuffers(buffer);
            }
            AL10.alDeleteSources(source);
        }
    }
}
