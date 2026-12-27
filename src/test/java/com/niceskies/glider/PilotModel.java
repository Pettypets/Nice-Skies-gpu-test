package com.niceskies.glider;

import net.runelite.api.Animation;
import net.runelite.api.AnimationController;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPCComposition;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;

/**
 * The gnome pilot. Usually he hangs from the front bar: his arms from one animation, his dangling legs from another.
 * Now and then he stands on top and surfs.
 */
class PilotModel extends FlyingModel
{
    private static final int FIRST_FRAME = 13; // his arms are up from here
    private static final int LAST_FRAME = 25;
    private static final int TICKS_PER_FRAME = 2;
    private static final double SIZE = 1.05;
    private static final double LEAN = 0.22;
    private static final double STANCE = Math.toRadians(70); // sideways, like on a board

    private final GliderModel glider;
    private Model model;
    private AnimationController arms;
    private AnimationController legs;
    private AnimationController standing;
    private boolean surfing;
    private double stance;
    private double lean;
    private int ticks;
    private boolean measured;
    private float handsUp;
    private float handsForward;
    private float middle;

    PilotModel(Pose pose, GliderModel glider)
    {
        super(pose);
        this.glider = glider;
    }

    boolean load(Client client)
    {
        if (model != null)
        {
            return true;
        }
        NPCComposition npc = client.getNpcDefinition(NpcID.PILOT_GRAND_TREE_APE);
        Animation armsUp = client.loadAnimation(AnimationID.WGS_HAZELMERE_CRYSTALSPELL);
        Animation dangling = client.loadAnimation(AnimationID.GRIM_GNOME_READY2);
        Animation upright = client.loadAnimation(AnimationID.POG_BOLRIE_KING);
        if (npc == null || npc.getModels() == null || armsUp == null || dangling == null || upright == null)
        {
            return false;
        }
        ModelData[] parts = new ModelData[npc.getModels().length];
        for (int i = 0; i < parts.length; i++)
        {
            parts[i] = client.loadModelData(npc.getModels()[i]);
            if (parts[i] == null)
            {
                return false;
            }
        }
        ModelData data = client.mergeModels(parts).cloneColors().cloneVertices();
        short[] from = npc.getColorToReplace();
        short[] to = npc.getColorToReplaceWith();
        for (int i = 0; from != null && to != null && i < from.length; i++)
        {
            data.recolor(from[i], to[i]);
        }
        data.scale(npc.getWidthScale(), npc.getHeightScale(), npc.getWidthScale());
        arms = new AnimationController(client, armsUp);
        legs = new AnimationController(client, dangling);
        standing = new AnimationController(client, upright);
        arms.setFrame(FIRST_FRAME);
        model = data.light();
        return true;
    }

    /** @param side 1 to look to his left while surfing, -1 to his right */
    void pose(boolean surfing, double side)
    {
        this.surfing = surfing;
        stance = STANCE * side;
    }

    boolean isSurfing()
    {
        return surfing;
    }

    /** On top he leans a little against the climbs and dips. */
    void balance(double time, double climb)
    {
        lean = -0.3 * climb + 0.07 * Math.sin(1.9 * time) + 0.04 * Math.sin(3.1 * time);
    }

    @Override
    public void tick(int ticksSinceLastFrame)
    {
        standing.tick(ticksSinceLastFrame);
        legs.tick(ticksSinceLastFrame);
        ticks += ticksSinceLastFrame;
        arms.setFrame(FIRST_FRAME + ticks / TICKS_PER_FRAME % (LAST_FRAME - FIRST_FRAME + 1));
    }

    @Override
    public Model getModel()
    {
        return surfing ? surf() : hang();
    }

    private Model surf()
    {
        Model posed = standing.animate(model);
        if (posed == null || posed == model)
        {
            return null;
        }
        float[][] points = pointsOf(posed);
        float feet = min(points[1]);
        beginPlacing();
        double s = Math.sin(stance);
        double c = Math.cos(stance);
        for (int i = 0; i < points[0].length; i++)
        {
            double side = (points[0][i] * c + points[2][i] * s) * SIZE;
            double forward = (points[2][i] * c - points[0][i] * s) * SIZE;
            double up = (points[1][i] - feet) * SIZE;
            place(posed, i, side, glider.top + up * Math.cos(lean) - forward * Math.sin(lean),
                glider.topForward - glider.span * 0.04 + up * Math.sin(lean) + forward * Math.cos(lean));
        }
        return posed;
    }

    private Model hang()
    {
        // The game animates into one shared model, so the legs are copied before the arms take their place
        Model posed = legs.animate(model);
        if (posed == null || posed == model)
        {
            return null;
        }
        float[][] low = pointsOf(posed);
        posed = arms.animate(model);
        if (posed == null || posed == model)
        {
            return null;
        }
        float[][] high = pointsOf(posed);
        blendLegs(low, high);
        // Measured on one frame only, so that his hands stay on the bar. Again every round, in case it was still loading
        if (!measured || arms.getFrame() == FIRST_FRAME)
        {
            measured = true;
            middle = (min(high[0]) + max(high[0])) / 2;
            handsForward = min(high[2]) + (max(high[2]) - min(high[2])) * 0.84f;
        }

        beginPlacing();
        double s = Math.sin(LEAN);
        double c = Math.cos(LEAN);
        for (int i = 0; i < high[0].length; i++)
        {
            double up = (high[1][i] - handsUp) * SIZE;
            double forward = (high[2][i] - handsForward) * SIZE;
            place(posed, i, glider.barLeft + (high[0][i] - middle) * SIZE,
                glider.barUp + up * c - forward * s, glider.barForward + up * s + forward * c);
        }
        return posed;
    }

    /** Everything below his belt comes from the other pose, moved so that both belts are in the same place. */
    private void blendLegs(float[][] low, float[][] high)
    {
        float bottom = min(high[1]);
        float height = max(high[1]) - bottom;
        if (!measured || arms.getFrame() == FIRST_FRAME)
        {
            handsUp = bottom + height * 0.80f;
        }
        int belt = 0;
        float[] move = new float[3];
        for (int pass = 0; pass < 2; pass++)
        {
            for (int i = 0; i < high[0].length; i++)
            {
                float at = (high[1][i] - bottom) / height;
                for (int axis = 0; axis < 3; axis++)
                {
                    if (pass == 0 && at >= 0.43f && at <= 0.53f)
                    {
                        move[axis] += high[axis][i] - low[axis][i];
                    }
                    else if (pass == 1)
                    {
                        float share = Math.max(0, Math.min(1, (0.54f - at) / 0.09f));
                        high[axis][i] += (low[axis][i] + move[axis] / Math.max(1, belt) - high[axis][i]) * share;
                    }
                }
                if (pass == 0 && at >= 0.43f && at <= 0.53f)
                {
                    belt++;
                }
            }
        }
    }
}
