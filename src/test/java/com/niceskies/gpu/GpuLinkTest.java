package com.niceskies.gpu;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.runelite.client.plugins.gpu.api.GpuApi;
import org.junit.Test;

/** Joining or leaving compiles the GPU plugin's shaders, which breaks it while it is off. */
public class GpuLinkTest
{
    private boolean running = true;
    private int extensions;
    private int compiles;
    private int viewUpdates;
    private final GpuLink gpu = new GpuLink(null, FakeApi.of()
        .answer("registerExtension", a -> change(1))
        .answer("unregisterExtension", a -> change(-1))
        .as(GpuApi.class), () -> running, () -> viewUpdates++);

    private Object change(int by)
    {
        assertTrue("the GPU plugin is off", running);
        extensions += by;
        compiles++;
        return null;
    }

    @Test
    public void joinsOnceAndLeaves()
    {
        gpu.show();
        gpu.show();
        gpu.hide(); // a place with the game's own sky
        gpu.show();
        assertEquals(1, compiles);
        gpu.stop();
        assertEquals(0, extensions);
        gpu.show();
        assertEquals(1, extensions);
    }

    /** The GPU plugin compiles a new program when we leave, so the old one must not be used after joining again. */
    @Test
    public void waitsForTheNewProgramAfterBeingTurnedOffAndOn()
    {
        gpu.show();
        gpu.onProgramCreate(1);
        gpu.stop();
        assertEquals(0, extensions);
        assertFalse("turned off", gpu.drawSkybox());

        gpu.show();
        assertEquals(1, extensions);
        assertEquals("joined, left and joined again", 3, compiles);
        assertFalse("the old program is gone", gpu.drawSkybox());
    }

    @Test
    public void staysJoinedWhileTheGpuPluginRestarts()
    {
        gpu.show();
        running = false;
        gpu.onContextDestroy();
        gpu.hide();
        running = true;
        gpu.show();
        assertEquals(1, compiles);
    }

    @Test
    public void joinsAgainAfterBothWereOff()
    {
        gpu.show();
        running = false;
        gpu.onContextDestroy();
        gpu.stop();
        running = true;
        assertNull("turned off, so the world's shader stays as it is", gpu.injectShaderExtension("rlst_frag_definitions"));
        gpu.onProgramCreate(1);
        assertFalse("turned off, so nothing is drawn", gpu.drawSkybox());
        gpu.show();
        assertEquals("not joined twice", 1, extensions);
    }

    @Test
    public void leavesTheViewAloneWhileHidden()
    {
        gpu.show();
        assertFalse("no program yet", gpu.drawSkybox());
        gpu.onProgramCreate(1);
        gpu.hide();
        assertFalse(gpu.drawSkybox());
        assertEquals(0, viewUpdates);
    }

    @Test
    public void stopsWithoutEverJoining()
    {
        running = false;
        gpu.stop();
        assertEquals(0, compiles);
    }
}
