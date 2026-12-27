package com.niceskies.sky;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.Test;

/**
 * The light on the world has to match the old plugin's exactly. {@code old-light.txt} was written by the old code itself,
 * for every half hour and six sets of settings. Only change it together with a color that is meant to change.
 */
public class LightColorsTest
{
    // Grass, sand, stone, water and flame, so that a failure shows which way things moved
    private static final int[] EXAMPLES = {23085, 7632, 8375, 39602, 6134};

    @Test
    public void sameLightAsTheOldPlugin() throws Exception
    {
        SkyTime time = new SkyTime();
        LightLevels levels = new LightLevels();
        LightColors colors = new LightColors();
        int[] world = new int[LightColors.TABLE_SIZE];
        int[] people = new int[LightColors.TABLE_SIZE];
        int lines = 0;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
            LightColorsTest.class.getResourceAsStream("old-light.txt"), StandardCharsets.UTF_8)))
        {
            for (String line = in.readLine(); line != null; line = in.readLine())
            {
                if (line.startsWith("#"))
                {
                    continue;
                }
                String[] old = line.split(" ");
                time.set(Double.parseDouble(old[0]));
                if (levels.set(time, Integer.parseInt(old[1]), Integer.parseInt(old[2]), Integer.parseInt(old[3])))
                {
                    colors.fill(levels, 100, world);
                    colors.fill(levels, levels.people, people);
                }
                StringBuilder now = new StringBuilder(String.format("%s %s %s %s %d %d %d %08x %08x", old[0], old[1], old[2],
                    old[3], levels.night, levels.golden, levels.moon, Arrays.hashCode(world), Arrays.hashCode(people)));
                for (int color : EXAMPLES)
                {
                    now.append(' ').append(world[color]);
                }
                assertEquals(line, now.toString());
                lines++;
            }
        }
        assertEquals(6 * 48, lines);
    }

    @Test
    public void onlyWorksWhenSomethingChanged()
    {
        SkyTime time = new SkyTime();
        time.set(13);
        LightLevels levels = new LightLevels();
        assertTrue("the first time", levels.set(time, 50, 80, 60));
        assertFalse(levels.set(time, 50, 80, 60));
        assertTrue("Night World Darkness", levels.set(time, 51, 80, 60));
        assertTrue("Sunrise/Sunset Warmth", levels.set(time, 51, 81, 60));
        assertTrue("Player & NPC Lighting", levels.set(time, 51, 81, 61));
        assertTrue(levels.isPlainDay());
        time.set(1);
        assertTrue("the time", levels.set(time, 51, 81, 61));
        assertFalse(levels.isPlainDay());
    }

    /** Players and NPCs keep their exact colors then, as they did in the old plugin. */
    @Test
    public void nothingChangesAtZeroStrength()
    {
        SkyTime time = new SkyTime();
        time.set(1);
        LightLevels levels = new LightLevels();
        levels.set(time, 100, 100, 0);
        int[] people = new int[LightColors.TABLE_SIZE];
        new LightColors().fill(levels, levels.people, people);
        for (int i = 0; i < people.length; i++)
        {
            assertEquals(i % 65536, people[i]);
        }
    }
}
