package com.niceskies.glider;

import java.util.Arrays;
import net.runelite.api.Model;
import net.runelite.api.RuneLiteObjectController;

/**
 * A game model that can fly in any position: it can pitch and roll, which the game's own objects cannot. The game draws
 * it in the world, so land and buildings hide it. Its corners are worked out again every frame.
 *
 * <p>Points are in the flyer's own directions: left, up and forward, in 1/128 tiles from the middle of the glider.
 */
abstract class FlyingModel extends RuneLiteObjectController
{
    /** How the whole group is turned. Shared by all its parts. */
    static final class Pose
    {
        double size = 1;
        double roll;
        double pitch; // above 0 is nose down
        double east;
        double north = 1;
    }

    private final Pose pose;
    private double sinRoll;
    private double cosRoll;
    private double sinPitch;
    private double cosPitch;

    FlyingModel(Pose pose)
    {
        this.pose = pose;
    }

    void beginPlacing()
    {
        sinRoll = Math.sin(pose.roll);
        cosRoll = Math.cos(pose.roll);
        sinPitch = Math.sin(pose.pitch);
        cosPitch = Math.cos(pose.pitch);
    }

    void place(Model model, int i, double left, double up, double forward)
    {
        double x = (left * cosRoll - up * sinRoll) * pose.size;
        double rolledUp = (left * sinRoll + up * cosRoll) * pose.size;
        double y = rolledUp * cosPitch - forward * pose.size * sinPitch;
        double z = rolledUp * sinPitch + forward * pose.size * cosPitch;
        model.getVerticesX()[i] = (float) (z * pose.east - x * pose.north);
        model.getVerticesY()[i] = (float) -y;
        model.getVerticesZ()[i] = (float) (x * pose.east + z * pose.north);
    }

    /** The game's models point south, with their height counted downwards. */
    static float[][] pointsOf(Model model)
    {
        int count = model.getVerticesCount();
        float[][] points = {
            Arrays.copyOf(model.getVerticesX(), count),
            Arrays.copyOf(model.getVerticesY(), count),
            Arrays.copyOf(model.getVerticesZ(), count)
        };
        for (int i = 0; i < count; i++)
        {
            points[1][i] = -points[1][i];
            points[2][i] = -points[2][i];
        }
        return points;
    }

    static float min(float[] values)
    {
        float min = values[0];
        for (float value : values)
        {
            min = Math.min(min, value);
        }
        return min;
    }

    static float max(float[] values)
    {
        float max = values[0];
        for (float value : values)
        {
            max = Math.max(max, value);
        }
        return max;
    }
}
