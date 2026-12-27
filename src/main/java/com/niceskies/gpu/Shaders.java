package com.niceskies.gpu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import static org.lwjgl.opengl.GL33C.*;

/** Reads and compiles our shader files. Everything here throws an {@link IllegalStateException} when a shader fails. */
final class Shaders
{
    static final String VERSION = "#version 330\n";

    private Shaders()
    {
    }

    static String read(String name)
    {
        try (InputStream in = Shaders.class.getResourceAsStream(name))
        {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (IOException ex)
        {
            throw new IllegalStateException(ex);
        }
    }

    static int program(String vertex, String fragment)
    {
        int program = glCreateProgram();
        try
        {
            attach(program, GL_VERTEX_SHADER, vertex);
            attach(program, GL_FRAGMENT_SHADER, fragment);
            glLinkProgram(program);
            if (glGetProgrami(program, GL_LINK_STATUS) != GL_TRUE)
            {
                throw new IllegalStateException(glGetProgramInfoLog(program));
            }
            return program;
        }
        catch (IllegalStateException ex)
        {
            glDeleteProgram(program);
            throw ex;
        }
    }

    private static void attach(int program, int type, String source)
    {
        int shader = glCreateShader(type);
        glShaderSource(shader, source);
        glCompileShader(shader);
        String problem = glGetShaderi(shader, GL_COMPILE_STATUS) == GL_TRUE ? null : glGetShaderInfoLog(shader);
        glAttachShader(program, shader);
        glDeleteShader(shader); // stays until the program is deleted
        if (problem != null)
        {
            throw new IllegalStateException(problem);
        }
    }
}
