package com.niceskies.sky;

import static com.niceskies.sky.SkyMath.lerpByte;
import static com.niceskies.sky.SkyMath.smoothstep01;

/**
 * Works out the sky gradient colors. Every sky has three: overhead, in the middle, and at the horizon. The horizon color
 * is also the game's distance fog. The bands are spread evenly between them.
 *
 * <p>There are three palettes, for midday, sunset (also used for sunrise) and dusk. Midnight is worked out from Night Sky
 * Darkness instead. All numbers are tuned, and {@code SkyColorsTest} compares them with the old plugin.
 */
public class SkyGradientColors
{
    public static final int BAND_COUNT = 11;

    /** Three colors of three OKLab numbers each: overhead, middle, horizon. */
    private static final int PALETTE_SIZE = 9;
    private static final int MIDDLE = 3;
    private static final int HORIZON = 6;

    private static final float[] DAY = palette(0x3E66AA, 0x6A92C8, 0x9CB7D2);
    private static final float[] SUNSET = palette(0x6C5084, 0xDC7852, 0xFAB24E);
    private static final float[] DUSK = palette(0x241B36, 0x503A52, 0x8E5842);

    private static final float[] GLOW = palette(0xFFF2DC, 0xFFF2DC, 0xFFF2DC);
    private static final float HORIZON_GLOW = 0.22f; // how far the horizon moves toward it, by day and at sunset
    private static final float NIGHT_GLOW = 0.26f;
    private static final float NIGHT_BLUE = 0.80f; // how blue the night gets as the Moon climbs
    private static final int MOONLIGHT_RED = 0x5A;
    private static final int MOONLIGHT_GREEN = 0x78;
    private static final int MOONLIGHT_BLUE = 0xB8;

    private static final float SHADOW_MAX_ALPHA = 0.84f;
    private static final int PATH_POINTS = 48;

    // The color overhead fills a large area, so a full step right below it looks like a hard edge. Under a dark top the
    // first step is this much smaller. Daylight keeps full steps
    private static final float FIRST_STEP_DARK = 0.25f;
    private static final float DARK_TOP = 0.30f;
    private static final float BRIGHT_TOP = 0.50f;

    /** Red, green and blue of every band, 0..255, from overhead down, and the horizon color last. */
    public final float[] bands = new float[(BAND_COUNT + 1) * 3];

    private final float[] sky = new float[PALETTE_SIZE];
    private final float[] night = new float[PALETTE_SIZE];
    private final float[] twilight = new float[PALETTE_SIZE];
    private final float[] pathLength = new float[PATH_POINTS + 1];
    private final float[] pathColor = new float[(PATH_POINTS + 1) * 3];

    /** The horizon color as {@code 0xRRGGBB}, for the game's fog. */
    public int horizonRgb()
    {
        int at = BAND_COUNT * 3;
        return Math.round(bands[at]) << 16 | Math.round(bands[at + 1]) << 8 | Math.round(bands[at + 2]);
    }

    /** @param nightSkyDepth Night Sky Darkness, 0..100 */
    public void compute(SkyTime time, int nightSkyDepth)
    {
        computeDay(time.sunHeight);
        if (time.night > 0.0f)
        {
            computeNight(time.moonHeight, nightSkyDepth);
            mix(sky, night, time.night);
        }
        // Sunset colors linger until the sky is fully dark
        float share = Math.min(1.0f, time.golden * (1.0f + 1.7f * time.night));
        if (share > 0.001f)
        {
            copy(SUNSET, twilight);
            mix(twilight, DUSK, (float) smoothstep01(0.35, 0.90, time.night));
            applyHorizonGlow(twilight);
            mix(sky, twilight, share);
        }
        computeBands();
    }

    private void computeDay(float sunHeight)
    {
        copy(DAY, sky);
        // The sky overhead is paler while the Sun is low
        for (int i = 0; i < MIDDLE; i++)
        {
            sky[i] += (sky[MIDDLE + i] - sky[i]) * 0.35f * (1.0f - sunHeight);
        }
        applyHorizonGlow(sky);
    }

    /** Makes the horizon a little brighter than its palette. */
    private static void applyHorizonGlow(float[] out)
    {
        for (int i = HORIZON; i < PALETTE_SIZE; i++)
        {
            out[i] += (GLOW[i] - out[i]) * HORIZON_GLOW;
        }
    }

    private void computeNight(float moonHeight, int nightSkyDepth)
    {
        // Starts neutral at moonrise and turns bluer as the Moon climbs
        float blue = moonHeight * NIGHT_BLUE;
        float depth = (Math.max(0, Math.min(100, nightSkyDepth)) - 50) / 50.0f; // -1..+1

        int r = lerpByte(58, 42, blue);
        int g = lerpByte(60, 56, blue);
        int b = lerpByte(66, 92, blue);
        float overR = 16.0f - 2.0f * blue;
        float overG = 17.0f + 7.0f * blue;
        float overB = 20.0f + 34.0f * blue;
        float overAlpha = SHADOW_MAX_ALPHA;
        if (depth > 0.0f)
        {
            float dark = 1.0f - 0.78f * depth;
            r = Math.max(5, Math.round(r * dark));
            g = Math.max(6, Math.round(g * dark));
            b = Math.max(7, Math.round(b * dark * (1.0f + 0.18f * blue)));
            overR = Math.max(2.0f, overR * dark);
            overG = Math.max(3.0f, overG * dark);
            overB = Math.max(4.0f, overB * dark * (1.0f + 0.25f * blue));
            overAlpha += (0.985f - SHADOW_MAX_ALPHA) * depth;
        }
        else if (depth < 0.0f)
        {
            float lift = -depth;
            r = lerpByte(r, 104, lift * 0.42f);
            g = lerpByte(g, 110, lift * 0.42f);
            b = lerpByte(b, 126, lift * 0.42f);
            overR += (44.0f - overR) * lift * 0.45f;
            overG += (52.0f - overG) * lift * 0.45f;
            overB += (72.0f - overB) * lift * 0.45f;
            overAlpha *= 1.0f - 0.34f * lift;
        }

        // Moonlit glow along the horizon
        float glow = NIGHT_GLOW * (1.0f - 0.55f * Math.max(0.0f, depth)) * (0.35f + 0.65f * NIGHT_BLUE);
        r = lerpByte(r, lerpByte(MOONLIGHT_RED, 98, 0.30f), glow);
        g = lerpByte(g, lerpByte(MOONLIGHT_GREEN, 136, 0.30f), glow);
        b = lerpByte(b, lerpByte(MOONLIGHT_BLUE, 214, 0.35f), glow);

        SkyOklab.fromRgb(r, g, b, night, HORIZON);
        SkyOklab.fromRgb(
            overR * overAlpha + r * (1.0f - overAlpha),
            overG * overAlpha + g * (1.0f - overAlpha),
            overB * overAlpha + b * (1.0f - overAlpha), night, 0);
        for (int i = 0; i < 3; i++)
        {
            night[MIDDLE + i] = (night[i] + night[HORIZON + i]) * 0.5f;
        }
    }

    /**
     * The colors follow a smooth curve through all three, in steps that look equally big, except for the first one.
     */
    private void computeBands()
    {
        for (int p = 0; p <= PATH_POINTS; p++)
        {
            float t = p / (float) PATH_POINTS;
            float over = 2.0f * (1.0f - t) * (0.5f - t);
            float mid = 4.0f * t * (1.0f - t);
            float low = 2.0f * t * (t - 0.5f);
            float step = 0.0f;
            for (int i = 0; i < 3; i++)
            {
                float value = sky[i] * over + sky[MIDDLE + i] * mid + sky[HORIZON + i] * low;
                pathColor[p * 3 + i] = value;
                if (p > 0)
                {
                    float change = value - pathColor[(p - 1) * 3 + i];
                    step += change * change;
                }
            }
            pathLength[p] = p == 0 ? 0.0f : pathLength[p - 1] + (float) Math.sqrt(step);
        }
        float firstStep = FIRST_STEP_DARK
            + (1.0f - FIRST_STEP_DARK) * (float) smoothstep01(DARK_TOP, BRIGHT_TOP, sky[0]);
        int p = 1;
        for (int band = 0; band <= BAND_COUNT; band++)
        {
            float wanted = band == 0 ? 0.0f
                : pathLength[PATH_POINTS] * (band - 1 + firstStep) / (BAND_COUNT - 1 + firstStep);
            while (p < PATH_POINTS && pathLength[p] < wanted)
            {
                p++;
            }
            float span = pathLength[p] - pathLength[p - 1];
            float f = span <= 0.0f ? 0.0f : Math.max(0.0f, Math.min(1.0f, (wanted - pathLength[p - 1]) / span));
            int from = (p - 1) * 3;
            SkyOklab.toRgb(
                pathColor[from] + (pathColor[from + 3] - pathColor[from]) * f,
                pathColor[from + 1] + (pathColor[from + 4] - pathColor[from + 1]) * f,
                pathColor[from + 2] + (pathColor[from + 5] - pathColor[from + 2]) * f, bands, band * 3);
        }
    }

    private static float[] palette(int overhead, int middle, int horizon)
    {
        float[] p = new float[PALETTE_SIZE];
        SkyOklab.fromRgb(overhead, p, 0);
        SkyOklab.fromRgb(middle, p, MIDDLE);
        SkyOklab.fromRgb(horizon, p, HORIZON);
        return p;
    }

    private static void copy(float[] from, float[] to)
    {
        System.arraycopy(from, 0, to, 0, PALETTE_SIZE);
    }

    private static void mix(float[] out, float[] other, float amount)
    {
        for (int i = 0; i < PALETTE_SIZE; i++)
        {
            out[i] += (other[i] - out[i]) * amount;
        }
    }
}
