package com.niceskies.sky;

/**
 * Converts colors to and from OKLab, a color space made of lightness and two hue axes. Equal steps in it look equal to
 * the eye, so colors blended in it keep clean in-between tones instead of turning muddy.
 */
final class SkyOklab
{
    private SkyOklab()
    {
    }

    /** Writes lightness and the two hue axes of a {@code 0xRRGGBB} color. */
    static void fromRgb(int rgb, float[] out, int offset)
    {
        fromRgb((rgb >>> 16) & 0xFF, (rgb >>> 8) & 0xFF, rgb & 0xFF, out, offset);
    }

    /** The same from separate channels, 0..255. */
    static void fromRgb(float red, float green, float blue, float[] out, int offset)
    {
        double r = toLinear(red);
        double g = toLinear(green);
        double b = toLinear(blue);
        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        out[offset] = (float) (0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s);
        out[offset + 1] = (float) (1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s);
        out[offset + 2] = (float) (0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s);
    }

    /** Writes red, green and blue, 0..255 and not rounded. */
    static void toRgb(float lightness, float a, float b, float[] out, int offset)
    {
        double l = lightness + 0.3963377774 * a + 0.2158037573 * b;
        double m = lightness - 0.1055613458 * a - 0.0638541728 * b;
        double s = lightness - 0.0894841775 * a - 1.2914855480 * b;
        l = l * l * l;
        m = m * m * m;
        s = s * s * s;
        out[offset] = fromLinear(4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s);
        out[offset + 1] = fromLinear(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s);
        out[offset + 2] = fromLinear(-0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s);
    }

    private static double toLinear(float channel)
    {
        double c = Math.max(0.0, Math.min(1.0, channel / 255.0));
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static float fromLinear(double value)
    {
        double c = Math.max(0.0, Math.min(1.0, value));
        return (float) (255.0 * (c <= 0.0031308 ? c * 12.92 : 1.055 * Math.pow(c, 1.0 / 2.4) - 0.055));
    }
}
