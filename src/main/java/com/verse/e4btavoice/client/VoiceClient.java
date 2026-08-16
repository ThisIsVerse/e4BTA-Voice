package com.verse.e4btavoice.client;

import com.verse.e4btavoice.E4BtaVoice;
import com.verse.e4btavoice.audio.OpenAlVoiceOutput;
import com.verse.e4btavoice.audio.VoiceJitterBuffer;
import com.verse.e4btavoice.config.VoiceConfig;
import com.verse.e4btavoice.config.PlayerVolumeStore;
import com.verse.e4btavoice.protocol.VoiceFrame;
import com.verse.e4btavoice.protocol.VoiceMode;
import com.verse.e4btavoice.protocol.VoicePacketCodec;
import com.verse.e4btavoice.network.VoiceRelayMessage;
import link.e4steam.steam.SteamRuntime;
import link.e4steam.steam.SteamVoiceApi;
import net.minecraft.client.Minecraft;
import net.minecraft.core.entity.player.Player;
import org.lwjgl.input.Keyboard;
import turniplabs.halplibe.helper.network.NetworkHandler;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

public final class VoiceClient implements AutoCloseable {
    private static final PlayerVolumeStore PLAYER_VOLUMES = new PlayerVolumeStore();
    private volatile VoiceConfig config;
    private final SteamRuntime runtime = SteamRuntime.get();
    private final SteamVoiceApi voice = runtime.voice();
    private final OpenAlVoiceOutput output;
    private final Map<UUID, VoiceJitterBuffer> jitter = new ConcurrentHashMap<>();
    private final Map<UUID, RateWindow> rateLimits = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<Decoded> decodedAudio = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<byte[]> outboundPackets = new ConcurrentLinkedQueue<>();
    private final AtomicInteger sequence = new AtomicInteger();
    private final AtomicInteger pendingDecodes = new AtomicInteger();
    private CompletableFuture<?> captureTask;
    private boolean recording;
    private boolean closed;
    private volatile long microphoneTestUntil;
    private volatile long capturedFrames;
    private volatile long sentFrames;
    private volatile long unsentFrames;
    private volatile long receivedFrames;
    private volatile long decodedFrames;
    private volatile long playedFrames;
    private volatile long oversizedFrames;
    private volatile int lastCaptureBytes;
    private volatile String lastError = "none";
    private long nextDiagnosticsLogAt;

    public VoiceClient(VoiceConfig config) {
        this.config = config;
        this.output = new OpenAlVoiceOutput(config.playbackVolume());
    }

    public void tick() {
        if (closed) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        Player player = minecraft.thePlayer;
        boolean testRequested = System.currentTimeMillis() < microphoneTestUntil;
        boolean sessionReady = config.enabled() && player != null && minecraft.currentWorld != null
                && runtime.localSteamId() != 0;
        boolean canTalk = sessionReady;
        boolean testing = sessionReady && testRequested;
        // Leave capture running between PTT presses so the first syllable is
        // not lost while Steam starts the recorder.
        if (canTalk != recording) setRecording(canTalk);
        if (recording && (captureTask == null || captureTask.isDone())) capture(player);
        drainOutboundPackets();
        drainDecoded(minecraft);
        output.tick();
        logDiagnosticsPeriodically(sessionReady);
    }

    private void setRecording(boolean enabled) {
        recording = enabled;
        E4BtaVoice.LOGGER.info("Steam microphone recording {}", enabled ? "started" : "stopped");
        CompletableFuture<Void> task = enabled ? voice.startRecording() : voice.stopRecording();
        task.exceptionally(error -> { fail("recording: " + rootMessage(error)); return null; });
    }

    private void capture(Player player) {
        UUID id = player.uuid;
        int dimension = player.world.dimension.id;
        float x = (float) player.x, y = (float) player.y, z = (float) player.z;
        captureTask = voice.captureAvailable().thenAccept(compressed -> {
            if (compressed.length == 0) return;
            lastCaptureBytes = compressed.length;
            capturedFrames++;
            if (capturedFrames == 1) E4BtaVoice.LOGGER.info("Captured first Steam voice frame ({} bytes)", compressed.length);
            if (compressed.length > VoicePacketCodec.MAX_COMPRESSED_BYTES) {
                oversizedFrames++;
                if (oversizedFrames == 1) E4BtaVoice.LOGGER.warn("Steam voice frame is too large for transport: {} bytes", compressed.length);
                return;
            }
            VoiceFrame frame = new VoiceFrame(sequence.getAndIncrement() & Integer.MAX_VALUE,
                    System.currentTimeMillis(), VoiceMode.NORMAL, id, dimension, x, y, z, compressed);
            byte[] packet = VoicePacketCodec.encode(frame);
            boolean testing = System.currentTimeMillis() < microphoneTestUntil;
            boolean transmitting = !config.muted()
                    && (!config.pushToTalk() || VoiceGameOptions.pushToTalkPressed());
            if (testing) {
                voice.decompress(compressed).whenComplete((pcm, error) -> {
                    if (error == null) {
                        decodedFrames++;
                        output.play(frame, pcm, config.normalRange());
                        playedFrames++;
                    } else fail("test decode: " + rootMessage(error));
                });
            }
            if (!testing && transmitting) {
                // HalpLibe sends from the client tick, not Steam's worker.
                if (outboundPackets.size() < 128) outboundPackets.add(packet);
                else unsentFrames++;
            }
        }).exceptionally(error -> { fail("capture: " + rootMessage(error)); return null; });
    }

    private void drainOutboundPackets() {
        byte[] packet;
        while ((packet = outboundPackets.poll()) != null) {
            try {
                NetworkHandler.sendToServer(new VoiceRelayMessage(packet));
                if (++sentFrames == 1) E4BtaVoice.LOGGER.info("Sent first e4BTA Voice frame to server relay");
            } catch (Throwable error) {
                unsentFrames++;
                fail("send: " + rootMessage(error));
            }
        }
    }

    public void receiveRelayed(byte[] packet) {
        try {
            VoiceFrame frame = VoicePacketCodec.decode(packet);
            if (++receivedFrames == 1) E4BtaVoice.LOGGER.info("Received first server-relayed voice frame");
            if (!allowFrame(0L, frame)) return;
            acceptFrame(frame);
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void acceptFrame(VoiceFrame frame) {
            VoiceJitterBuffer buffer = jitter.computeIfAbsent(frame.speakerId(), ignored -> new VoiceJitterBuffer(32));
            if (!buffer.offer(frame)) return;
            VoiceFrame ready = buffer.pollReady(1);
            if (ready != null && pendingDecodes.incrementAndGet() <= 64) {
                voice.decompress(ready.compressedAudio()).whenComplete((pcm, error) -> {
                    pendingDecodes.decrementAndGet();
                    if (error == null) {
                        decodedFrames++;
                        decodedAudio.add(new Decoded(ready, pcm));
                    } else fail("decode: " + rootMessage(error));
                });
            } else if (ready != null) {
                pendingDecodes.decrementAndGet();
            }
    }

    private boolean allowFrame(long remoteSteamId, VoiceFrame frame) {
        long now = System.currentTimeMillis();
        return rateLimits.computeIfAbsent(frame.speakerId(), ignored -> new RateWindow()).allow(now);
    }

    private void drainDecoded(Minecraft minecraft) {
        Decoded decoded;
        while ((decoded = decodedAudio.poll()) != null) {
            VoiceFrame frame = decoded.frame;
            Player local = minecraft.thePlayer;
            if (local == null || (frame.mode() != VoiceMode.GROUP && local.world.dimension.id != frame.dimension())) continue;
            Player speaker = minecraft.currentWorld.getPlayerEntityByUUID(frame.speakerId());
            if (speaker == null || speaker == local) continue;
            if (frame.mode() == VoiceMode.GROUP) {
                VoiceFrame positioned = new VoiceFrame(frame.sequence(), frame.capturedAtMillis(), frame.mode(),
                        frame.speakerId(), frame.dimension(), (float) local.x, (float) local.y, (float) local.z,
                        frame.compressedAudio());
                output.play(positioned, decoded.pcm, 256f, PLAYER_VOLUMES.get(frame.speakerId()) / 100.0f);
                if (++playedFrames == 1) E4BtaVoice.LOGGER.info("Played first group voice frame");
                continue;
            }
            float range = range(frame.mode());
            double dx = speaker.x - local.x, dy = speaker.y - local.y, dz = speaker.z - local.z;
            if (dx * dx + dy * dy + dz * dz > range * range) continue;
            VoiceFrame positioned = new VoiceFrame(frame.sequence(), frame.capturedAtMillis(), frame.mode(),
                    frame.speakerId(), frame.dimension(), (float) speaker.x, (float) speaker.y, (float) speaker.z,
                    frame.compressedAudio());
            output.play(positioned, decoded.pcm, range, PLAYER_VOLUMES.get(frame.speakerId()) / 100.0f);
            if (++playedFrames == 1) E4BtaVoice.LOGGER.info("Played first positional voice frame");
        }
    }

    public void updateConfig(VoiceConfig updated) {
        config = updated;
        output.setVolume(updated.playbackVolume());
    }

    public static PlayerVolumeStore playerVolumes() { return PLAYER_VOLUMES; }

    public boolean startMicrophoneTest() {
        if (runtime.localSteamId() == 0 || Minecraft.getMinecraft().thePlayer == null) {
            lastError = "Join an e4BTA world before testing";
            return false;
        }
        microphoneTestUntil = System.currentTimeMillis() + 5000;
        return true;
    }

    public Diagnostics diagnostics() {
        return new Diagnostics(recording, System.currentTimeMillis() < microphoneTestUntil,
                runtime.localSteamId() != 0, output.available(), capturedFrames, lastCaptureBytes,
                oversizedFrames, sentFrames, unsentFrames, receivedFrames, decodedFrames, playedFrames, lastError);
    }

    private void fail(String message) {
        lastError = message == null ? "unknown" : message;
        E4BtaVoice.LOGGER.warn("e4BTA Voice {}", lastError);
    }

    private void logDiagnosticsPeriodically(boolean sessionReady) {
        long now = System.currentTimeMillis();
        if (!sessionReady || now < nextDiagnosticsLogAt) return;
        nextDiagnosticsLogAt = now + 10_000L;
        int queuedFrames = jitter.values().stream().mapToInt(VoiceJitterBuffer::size).sum();
        E4BtaVoice.LOGGER.info(
                "Voice status: recording={}, captured={}, sent={}, received={}, decoded={}, played={}, pendingDecodes={}, queuedFrames={}, lastError={}",
                recording, capturedFrames, sentFrames, receivedFrames, decodedFrames, playedFrames,
                pendingDecodes.get(), queuedFrames, lastError);
    }

    private static String rootMessage(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null) root = root.getCause();
        return root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage();
    }

    private float range(VoiceMode mode) {
        return switch (mode) {
            case WHISPER -> config.whisperRange();
            case NORMAL -> config.normalRange();
            case SHOUT -> config.shoutRange();
            case GROUP -> 256f;
        };
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        if (recording) voice.stopRecording();
        output.close();
        jitter.clear();
        rateLimits.clear();
        decodedAudio.clear();
        outboundPackets.clear();
    }

    private record Decoded(VoiceFrame frame, SteamVoiceApi.Pcm pcm) {}

    public record Diagnostics(boolean recording, boolean microphoneTest, boolean steamReady, boolean audioReady,
                              long capturedFrames, int lastCaptureBytes, long oversizedFrames, long sentFrames,
                              long unsentFrames, long receivedFrames, long decodedFrames, long playedFrames,
                              String lastError) {}

    private static final class RateWindow {
        private long startedAt;
        private int packets;

        synchronized boolean allow(long now) {
            if (now - startedAt >= 1000) {
                startedAt = now;
                packets = 0;
            }
            return ++packets <= 40;
        }
    }
}
