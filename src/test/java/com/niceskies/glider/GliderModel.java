package com.niceskies.glider;

import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

/** The gnome glider itself, and where its front bar is. */
class GliderModel extends FlyingModel
{
    private static final int MODEL = 1323;

    private Model model;
    private float[][] points;
    double span;
    double barLeft;
    double barUp;
    double barForward;
    double top;
    double topForward;

    GliderModel(Pose pose)
    {
        super(pose);
    }

    /** False while the game has not loaded the model yet. */
    boolean load(Client client)
    {
        if (model != null)
        {
            return true;
        }
        ModelData data = client.loadModelData(MODEL);
        if (data == null)
        {
            return false;
        }
        // Twice, with the second one inside out: the sails are single sheets, and the graphics card skips their backs
        model = client.mergeModels(data, data).light();
        int faces = model.getFaceCount();
        for (int i = faces / 2; i < faces; i++)
        {
            swap(model.getFaceIndices1(), model.getFaceIndices2(), i);
            if (model.getFaceColors3()[i] >= 0) // others have one color, kept in the first
            {
                swap(model.getFaceColors1(), model.getFaceColors2(), i);
            }
        }
        points = pointsOf(model);
        faceForward();
        findBar();
        return true;
    }

    private static void swap(int[] a, int[] b, int i)
    {
        int old = a[i];
        a[i] = b[i];
        b[i] = old;
    }

    /** Puts its middle at 0 and turns it by quarter turns until the low bar is in front. */
    private void faceForward()
    {
        for (float[] axis : points)
        {
            float middle = (min(axis) + max(axis)) / 2;
            for (int i = 0; i < axis.length; i++)
            {
                axis[i] -= middle;
            }
        }
        float low = min(points[1]) + (max(points[1]) - min(points[1])) * 0.15f;
        double right = 0;
        double forward = 0;
        for (int i = 0; i < points[1].length; i++)
        {
            if (points[1][i] <= low)
            {
                right += points[0][i];
                forward += points[2][i];
            }
        }
        long quarters = Math.round(-Math.atan2(right, forward) / (Math.PI / 2));
        double c = Math.cos(quarters * Math.PI / 2);
        double s = Math.sin(quarters * Math.PI / 2);
        for (int i = 0; i < points[0].length; i++)
        {
            double x = points[0][i];
            double z = points[2][i];
            points[0][i] = (float) (x * c + z * s);
            points[2][i] = (float) (z * c - x * s);
        }
        span = Math.max(max(points[0]), max(points[2])) * 2;
    }

    /** The lowest part in the front half, without the drooping wingtips. */
    private void findBar()
    {
        double lowest = Double.MAX_VALUE;
        for (int i = 0; i < points[0].length; i++)
        {
            if (isInFront(i))
            {
                lowest = Math.min(lowest, points[1][i]);
            }
        }
        double[] from = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] to = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (int i = 0; i < points[0].length; i++)
        {
            for (int axis = 0; axis < 3 && isInFront(i) && points[1][i] <= lowest + span * 0.03; axis++)
            {
                from[axis] = Math.min(from[axis], points[axis][i]);
                to[axis] = Math.max(to[axis], points[axis][i]);
            }
        }
        barLeft = (from[0] + to[0]) / 2;
        barUp = (from[1] + to[1]) / 2;
        barForward = (from[2] + to[2]) / 2;

        top = max(points[1]);
        int highest = 0;
        for (int i = 0; i < points[1].length; i++)
        {
            if (points[1][i] >= top - 2)
            {
                topForward += points[2][i];
                highest++;
            }
        }
        topForward /= highest;
    }

    private boolean isInFront(int i)
    {
        return Math.abs(points[0][i]) <= span * 0.22 && points[2][i] >= span * 0.025;
    }

    @Override
    public Model getModel()
    {
        beginPlacing();
        for (int i = 0; i < points[0].length; i++)
        {
            place(model, i, points[0][i], points[1][i], points[2][i]);
        }
        return model;
    }
}
