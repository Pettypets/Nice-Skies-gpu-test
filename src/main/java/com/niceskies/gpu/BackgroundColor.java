package com.niceskies.gpu;

import net.runelite.api.Client;

/** The game's background color, which is also the color of its fog. Puts the old color back when we are done. */
public class BackgroundColor
{
    private final Client client;
    private boolean changed;
    private int ours;
    private int before;

    public BackgroundColor(Client client)
    {
        this.client = client;
    }

    public void set(int rgb)
    {
        int current = client.getSkyboxColor();
        // RuneLite's Skybox plugin can change it while ours is shown. Then that is the one to put back
        if (!changed || current != ours)
        {
            before = current;
        }
        changed = true;
        ours = rgb;
        client.setSkyboxColor(rgb);
    }

    public void restore()
    {
        if (changed)
        {
            changed = false;
            client.setSkyboxColor(before);
        }
    }
}
