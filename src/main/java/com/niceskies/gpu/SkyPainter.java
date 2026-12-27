package com.niceskies.gpu;

import com.niceskies.sky.SkyGradientColors;
import lombok.extern.slf4j.Slf4j;
import static org.lwjgl.opengl.GL33C.*;

/** Draws the sky with our own shader, before the world, and tells the world's shader about it. Client thread only. */
@Slf4j
public class SkyPainter
{
    /** Where the numbers of {@code sky_bands.glsl} go in a program. */
    private static final class Places
    {
        private int bands;
        private int view;
        private int lines;

        private void find(int program)
        {
            bands = glGetUniformLocation(program, "nsBands");
            view = glGetUniformLocation(program, "nsView");
            lines = glGetUniformLocation(program, "nsLines");
        }
    }

    private final Places own = new Places();
    private final Places world = new Places();
    private final float[] bands = new float[(SkyGradientColors.BAND_COUNT + 1) * 3];
    private final int[] viewport = new int[4];
    private boolean worldFound;
    private int program;
    private int emptyVao;
    private boolean broken;
    private int rows;
    private int horizonRow;
    private int span;

    /** @param rows the height of the game view. The other two come from {@code SkyHorizon} */
    public void setView(int rows, int horizonRow, int span)
    {
        this.rows = rows;
        this.horizonRow = horizonRow;
        this.span = span;
    }

    public void setColors(SkyGradientColors colors)
    {
        for (int i = 0; i < bands.length; i++)
        {
            // Whole numbers, like the fog, or the horizon would not be quite the same color
            bands[i] = Math.round(colors.bands[i]) / 255.0f;
        }
    }

    /** The GPU plugin has compiled a new program. It can have the same number as the old one. */
    void worldChanged()
    {
        worldFound = false;
    }

    /** Leaves OpenGL the way the GPU plugin had it, with {@code worldProgram} in use. */
    boolean draw(int worldProgram)
    {
        if (program == 0 && !create())
        {
            return false;
        }
        if (!worldFound)
        {
            world.find(worldProgram);
            worldFound = true;
        }
        glGetIntegerv(GL_VIEWPORT, viewport);
        send(world);

        glDisable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);
        glDepthMask(false);
        glUseProgram(program);
        send(own);
        glBindVertexArray(emptyVao);
        glDrawArrays(GL_TRIANGLES, 0, 3);

        glBindVertexArray(0);
        glUseProgram(worldProgram);
        glDepthMask(true);
        glEnable(GL_CULL_FACE);
        glEnable(GL_DEPTH_TEST);
        return true;
    }

    /** To the program in use. OpenGL ignores places that were not found. */
    private void send(Places to)
    {
        glUniform3fv(to.bands, bands);
        glUniform3f(to.view, viewport[1], viewport[3], rows);
        glUniform2f(to.lines, horizonRow, span);
    }

    /** Only while the GPU plugin is running. */
    void free()
    {
        if (program != 0)
        {
            glDeleteProgram(program);
            glDeleteVertexArrays(emptyVao);
            program = 0;
        }
        broken = false; // worth another try next time
    }

    /** A shader that does not work on someone's graphics card leaves them with a plain sky instead of a broken game. */
    private boolean create()
    {
        if (broken)
        {
            return false;
        }
        try
        {
            program = Shaders.program(Shaders.read("sky_vert.glsl"),
                Shaders.VERSION + Shaders.read("sky_bands.glsl") + Shaders.read("sky_frag.glsl"));
        }
        catch (IllegalStateException ex)
        {
            log.warn("The sky could not be created", ex);
            broken = true;
            return false;
        }
        own.find(program);
        emptyVao = glGenVertexArrays();
        return true;
    }
}
