package com.verse.e4btavoice.audio;

import com.verse.e4btavoice.protocol.VoiceFrame;

import java.util.Comparator;
import java.util.PriorityQueue;

/** Small bounded reorder buffer; stale voice is dropped instead of replayed late. */
public final class VoiceJitterBuffer {
    private final PriorityQueue<VoiceFrame> frames = new PriorityQueue<>(Comparator.comparingInt(VoiceFrame::sequence));
    private final int capacity;
    private int lastPlayedSequence = -1;

    public VoiceJitterBuffer(int capacity) {
        if (capacity < 2 || capacity > 128) throw new IllegalArgumentException("capacity out of range");
        this.capacity = capacity;
    }

    public synchronized boolean offer(VoiceFrame frame) {
        if (frame.sequence() <= lastPlayedSequence || frames.stream().anyMatch(f -> f.sequence() == frame.sequence())) {
            return false;
        }
        if (frames.size() >= capacity) frames.poll();
        return frames.offer(frame);
    }

    public synchronized VoiceFrame poll() {
        VoiceFrame frame = frames.poll();
        if (frame != null) lastPlayedSequence = frame.sequence();
        return frame;
    }

    public synchronized VoiceFrame pollReady(int minimumQueuedFrames) {
        if (frames.size() < minimumQueuedFrames) return null;
        return poll();
    }

    public synchronized int size() {
        return frames.size();
    }

    public synchronized void clear() {
        frames.clear();
        lastPlayedSequence = -1;
    }
}
