package com.niceskies.sky;

import static org.junit.Assert.assertEquals;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import org.junit.Test;

/**
 * The sky has to look exactly like the old plugin's. {@code old-sky.txt} was written by the old code itself, for every half
 * hour and four settings of Night Sky Darkness. Only change it together with a color that is meant to change.
 */
public class SkyColorsTest
{
    @Test
    public void sameColorsAsTheOldPlugin() throws Exception
    {
        SkyTime time = new SkyTime();
        SkyGradientColors colors = new SkyGradientColors();
        int lines = 0;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
            SkyColorsTest.class.getResourceAsStream("old-sky.txt"), StandardCharsets.UTF_8)))
        {
            for (String line = in.readLine(); line != null; line = in.readLine())
            {
                if (line.startsWith("#"))
                {
                    continue;
                }
                String[] old = line.split(" ");
                String at = old[0] + "h, darkness " + old[1];
                time.set(Double.parseDouble(old[0]));
                colors.compute(time, Integer.parseInt(old[1]));
                assertEquals(at, Double.parseDouble(old[2]), time.night, 1e-5);
                assertEquals(at, Double.parseDouble(old[3]), time.golden, 1e-5);
                assertEquals(at, Double.parseDouble(old[4]), time.sunHeight, 1e-5);
                assertEquals(at, Double.parseDouble(old[5]), time.moonHeight, 1e-5);
                assertEquals(at, old[6], String.format("%06x", colors.horizonRgb()));
                for (int i = 0; i < colors.bands.length; i++)
                {
                    assertEquals(at + ", band " + i / 3, Double.parseDouble(old[7 + i]), colors.bands[i], 0.002);
                }
                lines++;
            }
        }
        assertEquals(4 * 48, lines);
    }

    @Test
    public void theClockFollowsTheOffset()
    {
        double now = LocalTime.now().toSecondOfDay() / 3600.0;
        for (int offset : new int[]{-12, 0, 5, 12})
        {
            double apart = Math.abs(new SkyClock().hour(offset) - (now + offset + 24) % 24);
            assertEquals(0, Math.min(apart, 24 - apart), 0.01);
        }
    }

    /** The lowest band ends 8 rows below the point where the land ends, wherever the camera looks. */
    @Test
    public void theBandsEndAtTheEdgeOfTheLand()
    {
        assertEquals(500 + 8, SkyHorizon.row(Math.atan(1500 / 6400.0), 600, 1000, 1500, 50));
        assertEquals(500 + 141 + 8, SkyHorizon.row(0, 600, 1000, 1500, 50)); // 600 * 1500 / 6400
        assertEquals("looking straight down", -4000 + 8, SkyHorizon.row(Math.PI / 2 + 0.3, 600, 1000, 1500, 50));
        assertEquals(384, SkyHorizon.span(600, 1000));
        assertEquals(270, SkyHorizon.span(300, 1000));
    }
}
