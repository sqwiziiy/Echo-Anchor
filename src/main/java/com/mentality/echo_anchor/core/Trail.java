package com.mentality.echo_anchor.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Bounded path recorder shared by the game adapter and unit tests. */
public final class Trail {
    public static final int MAX_SAMPLES = 320;
    private final TrailPoint[] ring = new TrailPoint[MAX_SAMPLES];
    private int start;
    private int size;

    public void add(TrailPoint point) {
        if (size < MAX_SAMPLES) {
            ring[(start + size++) % MAX_SAMPLES] = point;
        } else {
            ring[start] = point;
            start = (start + 1) % MAX_SAMPLES;
        }
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }
    public TrailPoint get(int index) {
        if (index < 0 || index >= size) throw new IndexOutOfBoundsException(index);
        return ring[(start + index) % MAX_SAMPLES];
    }
    public TrailPoint fromNewest(double ageInSamples) {
        if (size == 0) throw new IllegalStateException("empty trail");
        double index = Math.max(0, Math.min(size - 1, size - 1 - ageInSamples));
        int lower = (int) Math.floor(index);
        int upper = Math.min(size - 1, lower + 1);
        return TrailPoint.lerp(get(lower), get(upper), index - lower);
    }
    public List<TrailPoint> snapshot() {
        List<TrailPoint> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) result.add(get(i));
        return Collections.unmodifiableList(result);
    }
}
