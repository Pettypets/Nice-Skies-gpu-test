package com.niceskies.glider;

import javax.inject.Inject;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.CommandExecuted;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

/** Test only: {@code ::glider} sends a gnome glider past, {@code ::glider 2} one twice as big, {@code ::glider surf} one with
 * the rare surfing pilot, {@code ::glider stop} ends it. */
@PluginDescriptor(name = "Glider test", description = "Test only: a gnome glider as an object in the world")
public class GliderTestPlugin extends Plugin
{
    @Inject
    private Client client;
    @Inject
    private ClientThread clientThread;

    private GliderFlight flight;
    private long lastFrame;

    @Override
    protected void shutDown()
    {
        clientThread.invoke(() ->
        {
            if (flight != null)
            {
                flight.stop();
                flight = null;
            }
        });
    }

    @Subscribe
    public void onBeforeRender(BeforeRender event)
    {
        long now = System.nanoTime();
        double seconds = Math.min(0.1, (now - lastFrame) / 1e9);
        lastFrame = now;
        if (flight != null && client.getGameState() == GameState.LOGGED_IN)
        {
            flight.update(seconds);
        }
    }

    @Subscribe
    public void onCommandExecuted(CommandExecuted event)
    {
        if (!event.getCommand().equalsIgnoreCase("glider"))
        {
            return;
        }
        String word = event.getArguments().length > 0 ? event.getArguments()[0] : "1";
        if (flight == null)
        {
            flight = new GliderFlight(client);
        }
        flight.stop();
        if (word.equalsIgnoreCase("stop"))
        {
            return;
        }
        Player player = client.getLocalPlayer();
        if (player == null || !player.getWorldView().isTopLevel())
        {
            say("not on a boat.");
            return;
        }
        double size = word.matches("\\d(\\.\\d+)?") ? Math.max(0.5, Double.parseDouble(word)) : 1;
        say(flight.start(player.getLocalLocation(), size, word.equalsIgnoreCase("surf")) ? flight.describe() : "still loading, try again.");
    }

    private void say(String text)
    {
        client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "Glider test: " + text, null);
    }
}
