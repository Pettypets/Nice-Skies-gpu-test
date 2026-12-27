package com.niceskies.sky;

/** Where the bands of the sky are on the screen, in rows of the game view from its top. */
public final class SkyHorizon
{
    private static final double MIN_SPAN = 0.27; // of the view's height
    private static final double SPAN = 0.64; // of the zoom
    private static final double BELOW_EDGE = 8.0; // rows

    private SkyHorizon()
    {
    }

    /**
     * The row the lowest band ends at. That is the edge of the land instead of the real horizon, which is higher up, or
     * there would be a strip without any bands above the land.
     */
    public static int row(double pitch, int zoom, int viewHeight, double cameraHeight, int drawDistanceTiles)
    {
        double away = drawDistanceTiles * 128.0;
        double down = cameraHeight * Math.cos(pitch) - away * Math.sin(pitch);
        double ahead = away * Math.cos(pitch) + cameraHeight * Math.sin(pitch);
        double row = ahead > 50.0 ? viewHeight * 0.5 + down * zoom / ahead : (pitch < 0.0 ? 5.0 : -4.0) * viewHeight;
        return (int) Math.round(Math.max(-4.0 * viewHeight, Math.min(5.0 * viewHeight, row)) + BELOW_EDGE);
    }

    /** How many rows the bands cover. The color overhead fills everything above them. */
    public static int span(int zoom, int viewHeight)
    {
        return Math.max((int) Math.round(viewHeight * MIN_SPAN), (int) Math.round(zoom * SPAN));
    }
}
