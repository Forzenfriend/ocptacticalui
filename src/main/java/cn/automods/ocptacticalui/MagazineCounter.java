// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

final class MagazineCounter {
    private int start;
    private int target;
    private int duration;
    private long since;

    MagazineCounter() {
    }

    int update(int live, long now, boolean reset) {
        if (reset || live < this.target || now < this.since) {
            this.duration = 0;
            this.target = live;
        } else if (live > this.target) {
            this.start = this.value(now);
            this.target = live;
            this.since = now;
            int added = live - this.start;
            this.duration = added <= 1 ? 0 : 100 + Math.min(added, 60) * 4;
        }
        return this.value(now);
    }

    private int value(long now) {
        if (this.duration == 0 || now - this.since >= (long)this.duration) {
            return this.target;
        }
        double t = (double)(now - this.since) / (double)this.duration;
        return this.start + (int)Math.round((double)(this.target - this.start) * t * (1.6 - 0.6 * t));
    }
}

