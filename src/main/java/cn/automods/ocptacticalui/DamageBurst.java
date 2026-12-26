// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

/** Times are in game milliseconds. Hits within one tick share a DPS bucket. */
final class DamageBurst {
    private final double[] bucket = new double[20];
    private long tick = Long.MIN_VALUE;
    private double lastHit, expires, sampled;
    double shownDamage, shownDistance, shownTotal, alpha;

    void clear() {
        tick = Long.MIN_VALUE;
        java.util.Arrays.fill(bucket, 0);
        lastHit = expires = sampled = shownDamage = shownDistance = shownTotal = alpha = 0;
    }

    void hit(double now, int duration, float amount, float meters) {
        if (!(amount > 0) || !Float.isFinite(amount) || meters < 0 || !Float.isFinite(meters)) return;
        if (now >= expires) clear();
        if (shownTotal == 0) sampled = now;
        else advance(now);
        lastHit = now;
        expires = now + duration;
        // Never interpolate one hit into the next, even on the same frame.
        shownDamage = amount;
        shownTotal += amount;
        shownDistance = meters;
        roll(now);
        bucket[Math.floorMod(tick, bucket.length)] += amount;
    }

    private void roll(double now) {
        long next = (long)Math.floor(now / 50.0);
        if (tick == Long.MIN_VALUE || next - tick >= bucket.length) {
            java.util.Arrays.fill(bucket, 0);
            tick = next;
        } else {
            while (tick < next) bucket[Math.floorMod(++tick, bucket.length)] = 0;
        }
    }

    double dps(double now) {
        roll(now);
        double sum = 0;
        for (double damage : bucket) sum += damage;
        return sum;
    }

    static int totalColor(double total, int fullRedAt) {
        double progress = Math.max(0, Math.min(1, total / Math.max(1, fullRedAt)));
        // Keep a non-zero green/blue component until the exact threshold, even for fractional hits.
        int channel = (int)Math.ceil(255 * (1 - progress));
        return 0xff0000 | channel << 8 | channel;
    }

    boolean shaking(double now) {
        return shownTotal > 0 && now - lastHit < 100;
    }

    boolean advance(double now) {
        if (shownTotal == 0) return false;
        if (now >= expires + 300) {
            clear();
            return false;
        }
        now = Math.max(sampled, now);
        double visible = Math.max(0, Math.min(now, expires) - sampled);
        alpha = (1 - (1 - alpha) * Math.exp(-visible * 0.01)) * Math.exp(-(now - sampled - visible) * 0.01);
        sampled = now;
        return alpha > 0.01;
    }
}
