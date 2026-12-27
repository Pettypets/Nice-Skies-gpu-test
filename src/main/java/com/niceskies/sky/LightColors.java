package com.niceskies.sky;

import java.util.Arrays;

/**
 * Which color each of the game's 65,536 colors becomes in the light of the moment. The game stores a color as one
 * number: 6 bits hue, 3 bits saturation and 7 bits brightness.
 *
 * <p>The numbers in here were tuned in-game with the old plugin.
 */
public class LightColors
{
    private static final int COLORS = 65536;
    private static final int BRIGHTNESSES = 128;
    /** All colors, then the 128 brightnesses of textured faces, which keep their hue. */
    public static final int TABLE_SIZE = COLORS + BRIGHTNESSES;

    // Red, green and blue
    private static final float[] MOONLIGHT = {0x5A / 255.0f, 0x78 / 255.0f, 0xB8 / 255.0f};
    private static final float[] SUNRISE = {0xE8 / 255.0f, 0x92 / 255.0f, 0x68 / 255.0f};
    private static final float[] SUNSET = {0xE0 / 255.0f, 0x6E / 255.0f, 0x38 / 255.0f};
    private static final float[] MOST_WARMTH = {1.48f, 1.30f, 1.35f};
    private static final float[] LEAST_WARMTH = {0.45f, 0.45f, 0.35f};

    private static final float NIGHT_DESATURATION = 0.25f;
    private static final float NIGHT_BLUE = 0.40f;
    private static final float PICKED_DARKNESS = 0.70f; // Night World Darkness when those two were picked
    private static final int COOL_GREY_HUE = 39; // moonlight blue, out of 64 hues
    private static final float LIGHT_SOURCE_GLOW = 0.35f; // how much of their light fires and lit windows keep

    private final float[] warmLight = new float[3];
    private final float[] rgb = new float[3];
    private float night;
    private float darkness;
    private float desaturation;
    private float blue;
    private float moonBlue;
    private float gold;

    /** Fills a table of {@link #TABLE_SIZE}. {@code strength} is 100 for the world, and the setting for players and NPCs. */
    public void fill(LightLevels levels, int strength, int[] table)
    {
        if (strength == 0)
        {
            Arrays.setAll(table, i -> i % COLORS);
            return;
        }
        prepare(levels, strength / 100.0f);
        boolean sunset = levels.golden > 0 && gold > 0.001f;
        int greyHue = greyHue(Math.abs(levels.golden) / (float) LightLevels.GOLDEN_STEPS * (strength / 100.0f));
        for (int brightness = 0; brightness < BRIGHTNESSES; brightness++)
        {
            float glow = glow(brightness);
            float dark = 1.0f - (1.0f - night * darkness * 0.86f);
            float lift = 0.05f * gold;
            table[COLORS + brightness] = scale(brightness, dark * (1.0f - glow * 0.90f), lift * (1.0f - glow * 0.5f));
            // The first 128 colors are the greys. They are never light sources
            table[brightness] = greyHue << 10 | scale(brightness, dark, lift);
            if (sunset)
            {
                // Sunset colors them like everything else, or white ice stays white next to ice that is nearly white
                Arrays.fill(rgb, brightness / 128.0f * (1.0f - dark));
                warm(gold);
                int warm = toGameColor(rgb[0], rgb[1], rgb[2]);
                table[brightness] = (warm & 0x380) != 0 ? warm : greyHue << 10 | warm & 0x7F;
            }
        }
        for (int color = BRIGHTNESSES; color < COLORS; color++)
        {
            int saturation = color >> 7 & 7;
            readGameColor(color >> 10, saturation, color & 0x7F);
            // Fire and lit windows are strongly colored. White cloth, marble and bone are not, so they get dark as well
            float glow = glow(color & 0x7F) * clamp((saturation - 2) / 3.0f);
            darken(night * (1.0f - glow * 0.90f));
            warm(gold * (1.0f - glow * 0.55f));
            table[color] = toGameColor(rgb[0], rgb[1], rgb[2]);
        }
    }

    private void prepare(LightLevels levels, float strength)
    {
        night = levels.night / (float) LightLevels.NIGHT_STEPS * strength;
        darkness = levels.darkness / 100.0f;
        // Nights lose some color and turn bluer, more so while the Moon is high. Both fade away as the setting goes to 0
        float nightColor = Math.min(1.0f, darkness / PICKED_DARKNESS);
        desaturation = NIGHT_DESATURATION * nightColor;
        blue = NIGHT_BLUE * nightColor;
        moonBlue = 0.35f + 0.65f * (levels.moon / (float) LightLevels.MOON_STEPS);

        gold = Math.abs(levels.golden) / (float) LightLevels.GOLDEN_STEPS * strength * (levels.warmth / 100.0f);
        float[] sun = levels.golden < 0 ? SUNRISE : SUNSET;
        float sunLuma = luma(sun[0], sun[1], sun[2]);
        for (int i = 0; i < 3; i++)
        {
            warmLight[i] = Math.min(MOST_WARMTH[i], Math.max(LEAST_WARMTH[i], sun[i] / sunLuma));
        }
    }

    private void darken(float share)
    {
        if (share <= 0.001f)
        {
            return;
        }
        float luma = luma(rgb[0], rgb[1], rgb[2]);
        float grey = Math.min(0.94f, share * desaturation * 0.94f);
        // Deep shadows stay clean, lighter colors get a little sheen
        float shadowGuard = Math.max(0.35f, Math.min(1.0f, (luma - 0.03f) / 0.22f));
        float tint = Math.min(0.88f, share * blue * moonBlue * 0.82f) * shadowGuard;
        float sheen = tint * clamp((luma - 0.10f) / 0.55f) * 0.045f;
        float light = 1.0f - Math.min(0.88f, share * darkness * 0.88f);
        for (int i = 0; i < 3; i++)
        {
            float moon = MOONLIGHT[i] / MOONLIGHT[2];
            float moonTint = 0.24f + 0.76f * moon;
            float c = rgb[i];
            c += (luma - c) * grey;
            c = c * (1.0f - tint) + (c * moonTint * 0.62f + luma * moonTint * 0.38f) * tint;
            rgb[i] = Math.min(1.0f, c + sheen * moon) * light;
        }
    }

    private void warm(float strength)
    {
        if (strength <= 0.001f)
        {
            return;
        }
        float share = Math.min(0.76f, strength * 0.58f);
        for (int i = 0; i < 3; i++)
        {
            rgb[i] = rgb[i] * (1.0f - share) + Math.min(1.0f, rgb[i] * warmLight[i]) * share;
        }
    }

    /**
     * The hue of whites and greys. The game has no true grey: they hold a little red, which is invisible in bright white
     * but looks brown once night darkens it. So the red turns into blue as night falls, in small steps past purple.
     * It is done halfway into the night, so that players and NPCs get there too, which are lit less strongly.
     */
    private int greyHue(float golden)
    {
        float cool = Math.min(1.0f, night * 2.0f) * Math.min(1.0f, darkness * 4.0f) * Math.max(0.0f, 1.0f - golden);
        return 64 - Math.round((64 - COOL_GREY_HUE) * cool) & 63;
    }

    /** How much a brightness counts as a light source. */
    private static float glow(int brightness)
    {
        return clamp((brightness - 106.0f) / 20.0f) * LIGHT_SOURCE_GLOW;
    }

    private static int scale(int brightness, float dark, float lift)
    {
        return Math.max(2, Math.min(127, Math.round(brightness * (1.0f - dark) * (1.0f + lift))));
    }

    private static float luma(float r, float g, float b)
    {
        return 0.299f * r + 0.587f * g + 0.114f * b;
    }

    private static float clamp(float value)
    {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    private void readGameColor(int hue, int saturation, int brightness)
    {
        float h = hue / 64.0f + 0.0078125f;
        float s = saturation / 8.0f + 0.0625f;
        float l = brightness / 128.0f;
        float q = l < 0.5f ? l * (1.0f + s) : l + s - l * s;
        float p = 2.0f * l - q;
        rgb[0] = channel(p, q, h + 1.0f / 3.0f);
        rgb[1] = channel(p, q, h);
        rgb[2] = channel(p, q, h - 1.0f / 3.0f);
    }

    private static float channel(float p, float q, float t)
    {
        t = t < 0.0f ? t + 1.0f : t > 1.0f ? t - 1.0f : t;
        if (t < 1.0f / 6.0f)
        {
            return p + (q - p) * 6.0f * t;
        }
        if (t < 0.5f)
        {
            return q;
        }
        return t < 2.0f / 3.0f ? p + (q - p) * (2.0f / 3.0f - t) * 6.0f : p;
    }

    private static int toGameColor(float red, float green, float blue)
    {
        float r = clamp(red);
        float g = clamp(green);
        float b = clamp(blue);
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float l = 0.5f * (max + min);
        float range = max - min;
        float h = 0.0f;
        float s = 0.0f;
        if (range >= 1e-5f)
        {
            s = l < 0.5f ? range / (max + min) : range / (2.0f - max - min);
            h = max == r ? (g - b) / range + (g < b ? 6.0f : 0.0f)
                : max == g ? (b - r) / range + 2.0f
                : (r - g) / range + 4.0f;
            h /= 6.0f;
        }
        int hue = Math.round((h - 0.0078125f) * 64.0f) & 63;
        int saturation = Math.max(0, Math.min(7, Math.round((s - 0.0625f) * 8.0f)));
        return hue << 10 | saturation << 7 | Math.max(2, Math.min(127, Math.round(l * 128.0f)));
    }
}
