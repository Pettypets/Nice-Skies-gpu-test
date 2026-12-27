package com.niceskies;

import com.niceskies.sky.SkyClock;
import javax.inject.Inject;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.CommandExecuted;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;

/**
 * Test only: {@code ::sky 18.5} shows the sky at 18:30, {@code ::sky play} runs through a day in two minutes, {@code ::sky}
 * goes back to the clock.
 */
@PluginDescriptor(name = "Sky test", description = "Test only: picks the time of the sky")
public class SkyTestPlugin extends Plugin
{
    @Inject
    private Client client;
    @Inject
    private PluginManager plugins;

    @Override
    protected void shutDown()
    {
        use(new SkyClock());
    }

    @Subscribe
    public void onCommandExecuted(CommandExecuted event)
    {
        if (!event.getCommand().equalsIgnoreCase("sky"))
        {
            return;
        }
        String word = event.getArguments().length > 0 ? event.getArguments()[0] : "";
        if (word.equalsIgnoreCase("play"))
        {
            use(new SkyClock()
            {
                @Override
                public double hour(int offsetHours)
                {
                    return System.currentTimeMillis() % 120_000 / 5000.0;
                }
            });
        }
        else if (word.matches("\\d{1,2}(\\.\\d+)?"))
        {
            double picked = Double.parseDouble(word) % 24;
            use(new SkyClock()
            {
                @Override
                public double hour(int offsetHours)
                {
                    return picked;
                }
            });
        }
        else
        {
            use(new SkyClock());
            word = "the clock";
        }
        client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "Sky test: " + word, null);
    }

    private void use(SkyClock clock)
    {
        for (Plugin plugin : plugins.getPlugins())
        {
            if (plugin instanceof NiceSkiesPlugin)
            {
                ((NiceSkiesPlugin) plugin).clock = clock;
            }
        }
    }
}
