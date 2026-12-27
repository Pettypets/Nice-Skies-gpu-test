package com.niceskies.gpu;

import static org.junit.Assert.assertEquals;

import net.runelite.api.Client;
import org.junit.Test;

/** The game has one background color, and RuneLite's Skybox plugin sets it too. Ours has to leave no trace. */
public class BackgroundColorTest
{
    private static final int BLACK = 0;
    private static final int OURS = 0x6FA8DC;
    private static final int THEIRS = 0xFF336699;

    private int color = BLACK;
    private final BackgroundColor background = new BackgroundColor(FakeApi.of()
        .answer("getSkyboxColor", a -> color)
        .answer("setSkyboxColor", a -> color = (Integer) a[0])
        .as(Client.class));

    @Test
    public void putsBackTheColorFromBefore()
    {
        color = THEIRS;
        for (int frame = 0; frame < 5; frame++)
        {
            background.set(OURS + frame);
            assertEquals(OURS + frame, color);
        }
        background.restore();
        assertEquals(THEIRS, color);

        color = BLACK; // no longer ours to change
        background.restore();
        assertEquals(BLACK, color);
    }

    @Test
    public void followsTheSkyboxPluginBeingTurnedOffAndOn()
    {
        color = THEIRS;
        background.set(OURS);
        color = BLACK; // turned off
        background.set(OURS);
        background.set(OURS);
        background.restore();
        assertEquals(BLACK, color);

        background.set(OURS);
        color = THEIRS; // on again
        background.set(OURS);
        background.restore();
        assertEquals(THEIRS, color);
    }
}
