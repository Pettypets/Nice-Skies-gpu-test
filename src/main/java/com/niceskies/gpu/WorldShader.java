package com.niceskies.gpu;

import lombok.extern.slf4j.Slf4j;
import static org.lwjgl.opengl.GL33C.*;

/**
 * The code we add to the GPU plugin's own shader: distant land fades into the sky behind it instead of one flat color.
 * It is tried on its own first and left out if that fails, because a broken shader would stop the whole game view.
 */
@Slf4j
class WorldShader
{
    // The names we use from the GPU plugin's shader
    private static final String STAND_INS = "in float fFogAmount;\nuniform vec4 fogColor;\nout vec4 FragColor;\n";

    private String definitions;
    private String main;

    /** The code for one place in the GPU plugin's shader, or null. */
    String codeFor(String hook)
    {
        switch (hook)
        {
            case "rlst_frag_definitions":
                tryOut();
                return definitions;
            case "rlst_frag_main_post":
                return main;
            default:
                return null;
        }
    }

    private void tryOut()
    {
        definitions = null;
        main = null;
        try
        {
            String newDefinitions = Shaders.read("sky_bands.glsl") + Shaders.read("fog_definitions.glsl");
            String newMain = Shaders.read("fog_main.glsl");
            glDeleteProgram(Shaders.program(
                Shaders.VERSION + "out float fFogAmount;\nvoid main() {\n  fFogAmount = 1.0;\n  gl_Position = vec4(1);\n}\n",
                Shaders.VERSION + STAND_INS + newDefinitions + "void main() {\n  FragColor = vec4(1);\n" + newMain + "}\n"));
            definitions = newDefinitions;
            main = newMain;
        }
        catch (IllegalStateException ex)
        {
            log.warn("Distant land keeps its plain fog", ex);
        }
    }
}
