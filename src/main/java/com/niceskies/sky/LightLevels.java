package com.niceskies.sky;

/**
 * How strong the light on the world is, in small steps. The colors are only worked out again when a step or a setting
 * changes, not every frame.
 */
public class LightLevels
{
    static final int NIGHT_STEPS = 32;
    static final int GOLDEN_STEPS = 16;
    static final int MOON_STEPS = 8;

    /** 0 by day, 32 in the middle of the night. */
    int night = -1;
    /** Below 0 for sunrise, above 0 for sunset, at most 16 either way. */
    int golden;
    /** How high the Moon is, 0..8. */
    int moon;
    // The settings, 0..100
    int darkness;
    int warmth;
    int people;
    private boolean changed;

    /** Whether anything changed since the last time. The settings are Night World Darkness, Sunrise/Sunset Warmth and Player & NPC Lighting. */
    public boolean set(SkyTime time, int darkness, int warmth, int people)
    {
        changed = false;
        this.darkness = keep(this.darkness, darkness);
        this.warmth = keep(this.warmth, warmth);
        this.people = keep(this.people, people);
        night = keep(night, darkness > 0 ? Math.round(time.night * NIGHT_STEPS) : 0);
        int warm = warmth > 0 ? Math.round(time.golden * GOLDEN_STEPS) : 0;
        golden = keep(golden, time.morning ? -warm : warm);
        moon = keep(moon, night > 0 ? Math.round(time.moonHeight * MOON_STEPS) : 0);
        return changed;
    }

    /** By day the world keeps its own colors, so the light can be switched off. */
    public boolean isPlainDay()
    {
        return night == 0 && golden == 0;
    }

    private int keep(int old, int now)
    {
        changed |= old != now;
        return now;
    }
}
