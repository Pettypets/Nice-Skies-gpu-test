package com.niceskies;

import com.niceskies.glider.GliderTestPlugin;
import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/** Starts RuneLite with Nice Skies. */
public class NiceSkiesPluginTest
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(NiceSkiesPlugin.class, GliderTestPlugin.class, SkyTestPlugin.class);
        RuneLite.main(args);
    }
}
