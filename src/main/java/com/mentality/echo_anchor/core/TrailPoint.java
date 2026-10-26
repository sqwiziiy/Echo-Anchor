package com.mentality.echo_anchor.core;

public record TrailPoint(double x, double y, double z, float yaw, float pitch, long tick) {
    public static TrailPoint lerp(TrailPoint a, TrailPoint b, double t) {
        return new TrailPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t,
                a.z + (b.z - a.z) * t, a.yaw + (b.yaw - a.yaw) * (float) t,
                a.pitch + (b.pitch - a.pitch) * (float) t, a.tick + (long) ((b.tick - a.tick) * t));
    }
}
