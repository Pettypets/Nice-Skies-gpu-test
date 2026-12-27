package com.niceskies.sky;

final class SkyMath
{
    private SkyMath()
    {
    }

    /** From 0 to 1 between the two edges, slow at both ends. */
    static double smoothstep01(double edge0, double edge1, double x)
    {
        double t = Math.max(0.0, Math.min(1.0, (x - edge0) / (edge1 - edge0)));
        return t * t * (3.0 - 2.0 * t);
    }

    /** Blends two color channels, rounded. */
    static int lerpByte(int a, int b, float t)
    {
        return Math.max(0, Math.min(255, Math.round(a + (b - a) * t)));
    }
}
