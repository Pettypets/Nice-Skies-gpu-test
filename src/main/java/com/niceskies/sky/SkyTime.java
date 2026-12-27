package com.niceskies.sky;

import static com.niceskies.sky.SkyMath.smoothstep01;

/**
 * How much day, night and sunset there is at an hour. The Sun is up from 7:00 to 19:00, highest at 13:00.
 *
 * <p>The curves were tuned for a day from 5:15 to 18:45 and still use those hours: {@link #tunedHour} looks up which of
 * them belongs to the hour on the clock.
 */
public class SkyTime
{
    /** The Sun sets and the Moon rises. Twelve hours later they swap again. Everything moves along with this. */
    static final double SUNSET_HOUR = 19.0;

    // How high the Sun and Moon were, and for how long, while the colors were tuned
    private static final double SUN_EDGE_DEG = -13.6;
    private static final double MOON_EDGE_DEG = -14.6;
    private static final double SUN_APEX_DEG = 24.0;
    private static final double MOON_APEX_DEG = 22.0;
    private static final double SPAN_HOURS = 13.2;
    private static final double LONGER_DAY_HOURS = 0.75;

    /** 0 by day, 1 at night. */
    float night;
    /** How much sunrise or sunset, 0..1. */
    float golden;
    /** Before the Sun is highest, so {@link #golden} is a sunrise. */
    boolean morning;
    /** 0 below the horizon, 1 only when it is highest. */
    float sunHeight;
    float moonHeight;

    public void set(double clockHour)
    {
        double hour = tunedHour(clockHour);
        double daylight;
        double gold;
        morning = hour < 12.0;
        if (morning)
        {
            daylight = smoothstep01(4.6, 7.6, hour);
            double dawnIn = smoothstep01(4.5, 6.0, hour);
            double dawnOut = 1.0 - smoothstep01(6.2, 8.4, hour);
            gold = 0.76 * dawnIn * dawnOut;
        }
        else
        {
            daylight = 1.0 - smoothstep01(16.6, 19.6, hour);
            double preWarm = 0.16 * smoothstep01(13.5, 16.5, hour);
            double sunsetSurge = smoothstep01(15.6, 17.8, hour);
            double duskFade = 1.0 - smoothstep01(17.9, 19.8, hour);
            gold = Math.max(preWarm * duskFade, sunsetSurge * duskFade);
        }
        night = (float) (1.0 - daylight);
        golden = (float) gold;
        sunHeight = height(hour, 12.0, SUN_APEX_DEG, SUN_EDGE_DEG, 1.40);
        moonHeight = height(hour, 0.0, MOON_APEX_DEG, MOON_EDGE_DEG, 1.25);
    }

    /** 5:15 when the Sun rises, 12:00 when it is highest, 18:45 when it sets and 0:00 in the middle of the night. */
    static double tunedHour(double clockHour)
    {
        double hour = clockHour - (SUNSET_HOUR - 18.0);
        double tuned = (hour - LONGER_DAY_HOURS * Math.sin(hour * Math.PI / 12.0)) % 24.0;
        return tuned < 0.0 ? tuned + 24.0 : tuned;
    }

    private static float height(double hour, double apexHour, double apexDeg, double edgeDeg, double curve)
    {
        double share = (elevation(hour, apexHour, apexDeg, edgeDeg) + 4.0) / (apexDeg + 4.0);
        return (float) Math.pow(Math.max(0.0, Math.min(1.0, share)), curve);
    }

    private static double elevation(double hour, double apexHour, double apexDeg, double edgeDeg)
    {
        double fromApex = ((hour - apexHour + 12.0) % 24.0 + 24.0) % 24.0 - 12.0;
        double halfSpan = SPAN_HOURS * 0.5;
        double start = -Math.asin(Math.min(0.707, -sinDeg(edgeDeg) / sinDeg(apexDeg)));
        if (Math.abs(fromApex) <= halfSpan)
        {
            double angle = start + (Math.PI - 2.0 * start) * (fromApex + halfSpan) / SPAN_HOURS;
            return Math.toDegrees(Math.asin(Math.sin(angle) * sinDeg(apexDeg)));
        }
        double below = (fromApex > halfSpan ? fromApex - halfSpan : fromApex + 24.0 - halfSpan) / (24.0 - SPAN_HOURS);
        return Math.toDegrees(Math.asin(Math.sin(start) * sinDeg(apexDeg))) - 12.0 * Math.sin(below * Math.PI);
    }

    private static double sinDeg(double degrees)
    {
        return Math.sin(Math.toRadians(degrees));
    }
}
