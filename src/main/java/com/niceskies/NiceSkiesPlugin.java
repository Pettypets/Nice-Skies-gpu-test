package com.niceskies;

import com.google.inject.Provides;
import com.niceskies.gpu.BackgroundColor;
import com.niceskies.gpu.GpuLink;
import com.niceskies.sky.SkyClock;
import com.niceskies.sky.SkyGradientColors;
import com.niceskies.sky.SkyHorizon;
import com.niceskies.sky.SkyTime;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.gpu.GpuPlugin;
import net.runelite.client.plugins.gpu.api.GpuApi;

@PluginDescriptor(
    name = "Nice Skies",
    description = "A sky with day, night, sunrise and sunset. Needs the GPU plugin",
    tags = {"sky", "skybox", "day", "night", "atmosphere"}
)
@PluginDependency(GpuPlugin.class)
public class NiceSkiesPlugin extends Plugin
{
    private static final long COLOR_TIME_MS = 100; // the colors hardly change in between
    private static final double USUAL_CAMERA_HEIGHT = 480.0;

    @Inject
    private Client client;
    @Inject
    private ClientThread clientThread;
    @Inject
    private GpuApi gpuApi;
    @Inject
    private NiceSkiesConfig config;

    SkyClock clock = new SkyClock();

    // Only used on the client thread
    private GpuLink gpu;
    private BackgroundColor background;
    private boolean started;
    private final SkyTime time = new SkyTime();
    private final SkyGradientColors colors = new SkyGradientColors();
    private long lastColors;

    @Provides
    NiceSkiesConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(NiceSkiesConfig.class);
    }

    @Override
    protected void startUp()
    {
        clientThread.invoke(() ->
        {
            if (gpu == null)
            {
                gpu = new GpuLink(this, gpuApi, this::isGpuRunning, this::updateView);
                background = new BackgroundColor(client);
            }
            started = true;
        });
    }

    @Override
    protected void shutDown()
    {
        clientThread.invoke(() ->
        {
            started = false;
            background.restore();
            gpu.stop();
        });
    }

    @Subscribe(priority = -1000) // after RuneLite's Skybox plugin, which sets the same color
    public void onBeforeRender(BeforeRender event)
    {
        if (!started)
        {
            return;
        }
        if (!canShowSky())
        {
            background.restore();
            gpu.hide();
            return;
        }
        long now = System.currentTimeMillis() / COLOR_TIME_MS;
        if (now != lastColors)
        {
            lastColors = now;
            time.set(clock.hour(config.skyTimeOffset()));
            colors.compute(time, config.nightSkyDepth());
            gpu.painter.setColors(colors);
        }
        background.set(colors.horizonRgb()); // also the color of the fog
        gpu.show();
    }

    /** Just before the sky is drawn, because the game only moves the camera after {@link BeforeRender}. */
    private void updateView()
    {
        int rows = client.getViewportHeight();
        int zoom = Math.max(1, client.getScale());
        WorldView world = client.getTopLevelWorldView();
        gpu.painter.setView(rows, SkyHorizon.row(client.getCameraFpPitch(), zoom, rows, cameraHeight(world),
            world.getScene().getDrawDistance()), SkyHorizon.span(zoom, rows));
    }

    /** Above the ground floor where the player is, so that upstairs the horizon does not move. */
    private double cameraHeight(WorldView world)
    {
        Player player = client.getLocalPlayer();
        if (player == null)
        {
            return USUAL_CAMERA_HEIGHT;
        }
        LocalPoint place = player.getLocalLocation();
        if (!player.getWorldView().isTopLevel())
        {
            WorldEntity boat = world.worldEntities().byIndex(player.getWorldView().getId());
            place = boat == null ? null : boat.getLocalLocation();
        }
        double height = place == null ? 0 : Perspective.getTileHeight(client, place, 0) - client.getCameraFpZ();
        return height >= 80.0 && height <= 25000.0 ? height : USUAL_CAMERA_HEIGHT;
    }

    private boolean canShowSky()
    {
        if (client.getGameState().getState() < GameState.LOADING.getState() || !isGpuRunning())
        {
            return false;
        }
        WorldView world = client.getTopLevelWorldView();
        // Some places have a sky of the game's own, which the GPU plugin draws instead of ours
        return world != null && world.getScene() != null && world.getScene().getSkybox() == null;
    }

    /** Not with 117 HD, which takes the GPU plugin's place. */
    private boolean isGpuRunning()
    {
        return client.getDrawCallbacks() instanceof GpuPlugin;
    }
}
