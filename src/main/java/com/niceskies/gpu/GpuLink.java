package com.niceskies.gpu;

import java.util.function.BooleanSupplier;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.gpu.api.GpuApi;
import net.runelite.client.plugins.gpu.api.GpuExtension;

/**
 * The only class that talks to RuneLite's GPU API. Client thread only.
 *
 * <p>Adding or removing an extension makes the GPU plugin compile its shaders again, which must not happen while it is
 * off. So we join once it runs, and stay joined but hidden if Nice Skies is turned off while the GPU plugin is off too.
 */
public class GpuLink extends GpuExtension
{
    public final SkyPainter painter = new SkyPainter();
    private final WorldShader worldShader = new WorldShader();

    private final Plugin owner;
    private final GpuApi api;
    private final BooleanSupplier gpuRunning;
    private final Runnable updateView;
    private boolean joined;
    private boolean leftBehind; // still joined from before Nice Skies was turned off
    private boolean shown;
    private int worldProgram;

    /** @param updateView runs right before the sky is drawn */
    public GpuLink(Plugin owner, GpuApi api, BooleanSupplier gpuRunning, Runnable updateView)
    {
        this.owner = owner;
        this.api = api;
        this.gpuRunning = gpuRunning;
        this.updateView = updateView;
    }

    /** Call only while the GPU plugin is running. */
    public void show()
    {
        shown = true;
        if (leftBehind)
        {
            leave(); // the shaders were compiled without our part
        }
        if (!joined)
        {
            joined = true;
            api.registerExtension(owner, this);
        }
    }

    public void hide()
    {
        shown = false;
    }

    /** Nice Skies is turned off. */
    public void stop()
    {
        hide();
        if (!joined)
        {
            return;
        }
        if (gpuRunning.getAsBoolean())
        {
            painter.free(); // leaving does not call onContextDestroy()
            leave();
        }
        else
        {
            leftBehind = true;
        }
    }

    private void leave()
    {
        joined = false;
        leftBehind = false;
        worldProgram = 0; // compiling again replaces it, and nobody tells us once we have left
        api.unregisterExtension(owner, this);
    }

    @Override
    public void onContextCreate()
    {
        // Not called when the GPU plugin was already running, so the sky is created when it is first drawn
    }

    @Override
    public void onContextDestroy()
    {
        painter.free();
        worldProgram = 0;
    }

    @Override
    public void onProgramCreate(int program)
    {
        worldProgram = program;
        painter.worldChanged();
    }

    @Override
    public String injectShaderExtension(String hook)
    {
        return joined && !leftBehind ? worldShader.codeFor(hook) : null;
    }

    @Override
    public boolean drawSkybox()
    {
        if (!shown || worldProgram == 0)
        {
            return false;
        }
        updateView.run();
        return painter.draw(worldProgram);
    }

    @Override
    public void onPostDrawToplevel()
    {
    }
}
