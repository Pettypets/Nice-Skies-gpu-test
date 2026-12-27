package com.niceskies.glider;

import java.util.Random;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.Perspective;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/**
 * One flight from the horizon, past the player and back to the horizon, with a barrel roll and a loop. Distances are in
 * 1/128 tiles, times in seconds.
 *
 * <p>The game only draws objects in the loaded area. A glider farther away is put on the same line from the camera, but
 * nearer and just as much smaller, which looks exactly the same.
 */
class GliderFlight
{
    private static final double AWAY = 20 * 128;
    private static final double HALF_PATH = 260 * 128;
    private static final double HEIGHT = 1100;
    private static final double SPEED = 400;
    private static final double FAR_SPEED = 6; // times faster when it is far away, or it would take minutes
    private static final double FAR_FROM = 30 * 128;
    private static final double FAR_TO = 130 * 128;
    private static final double SURF_CHANCE = 1 / 8.0;
    private static final double ROLL_AT = -17 * 128;
    private static final double ROLL_TIME = 2.1;
    private static final double LOOP_AT = -4 * 128;
    private static final double LOOP_TIME = 2.8;
    private static final int TRICK_STEPS = 18; // tricks turn in steps, like the game's own animations
    private static final int EDGE = 2 * 128;
    private static final int DRAW_MARGIN = 8; // tiles

    private final Client client;
    private final Random random = new Random();
    private final FlyingModel.Pose pose = new FlyingModel.Pose();
    private final GliderModel glider = new GliderModel(pose);
    private final PilotModel pilot = new PilotModel(pose, glider);

    private boolean flying;
    private double size;
    private double centerEast; // from the corner of the world map, so it stays put when a new area loads
    private double centerNorth;
    private double ground;
    private double headingEast;
    private double headingNorth;
    private double along;
    private double time;
    private double rollStart;
    private double loopStart;
    private double curve;

    GliderFlight(Client client)
    {
        this.client = client;
    }

    /** False when the models are not loaded yet. */
    boolean start(LocalPoint player, double size, boolean surf)
    {
        if (!glider.load(client) || !pilot.load(client))
        {
            return false;
        }
        WorldView world = client.getTopLevelWorldView();
        this.size = size;
        double yaw = client.getCameraFpYaw();
        double aheadEast = -Math.sin(yaw);
        double aheadNorth = Math.cos(yaw);
        // It comes from ahead at an angle, so that the player sees it appear
        double side = random.nextBoolean() ? 1 : -1;
        double angle = Math.toRadians(20 + 15 * random.nextDouble());
        headingEast = aheadNorth * side * Math.cos(angle) - aheadEast * Math.sin(angle);
        headingNorth = -aheadEast * side * Math.cos(angle) - aheadNorth * Math.sin(angle);
        double awayEast = -headingNorth * side;
        double awayNorth = headingEast * side;
        centerEast = world.getBaseX() * 128.0 + player.getX() + awayEast * AWAY;
        centerNorth = world.getBaseY() * 128.0 + player.getY() + awayNorth * AWAY;
        pilot.pose(surf || random.nextDouble() < SURF_CHANCE, -side); // a surfer looks at the player
        ground = Perspective.getTileHeight(client, player, world.getPlane());
        curve = random.nextDouble() * 2 * Math.PI;
        along = -HALF_PATH;
        time = 0;
        rollStart = -1;
        loopStart = -1;
        flying = true;
        return true;
    }

    void stop()
    {
        flying = false;
        client.removeRuneLiteObject(glider);
        client.removeRuneLiteObject(pilot);
    }

    void update(double seconds)
    {
        if (!flying)
        {
            return;
        }
        time += seconds;
        rollStart = rollStart < 0 && along > ROLL_AT ? time : rollStart;
        loopStart = loopStart < 0 && along > LOOP_AT ? time : loopStart;
        double roll = trick(rollStart, ROLL_TIME);
        double loop = trick(loopStart, LOOP_TIME);
        boolean looping = loop > 0 && loop < 1;
        double forward = SPEED * (1 + (FAR_SPEED - 1) * smooth((Math.abs(along) - FAR_FROM) / (FAR_TO - FAR_FROM)));
        along += forward * seconds * (looping ? 0.22 : 1);
        if (along > HALF_PATH)
        {
            stop();
            return;
        }

        // A slow curve sideways, and slow climbs and dips
        double sideways = 380 * Math.sin(0.3 * time + curve);
        double sidewaysSpeed = 114 * Math.cos(0.3 * time + curve);
        double up = 130 * Math.sin(0.9 * time);
        double upSpeed = 117 * Math.cos(0.9 * time);
        double radius = 0.85 * glider.span * size;
        double turned = loop * 2 * Math.PI;
        double ahead = along + radius * Math.sin(turned);
        up += radius * (1 - Math.cos(turned));

        double leftEast = -headingNorth;
        double leftNorth = headingEast;
        double east = headingEast * forward + leftEast * sidewaysSpeed;
        double north = headingNorth * forward + leftNorth * sidewaysSpeed;
        double speed = Math.hypot(east, north);
        pose.east = east / speed;
        pose.north = north / speed;
        double climb = -Math.atan2(upSpeed, speed);
        pose.pitch = -step(loop) + climb;
        pilot.balance(time, climb);
        pose.roll = step(roll) + 0.45 * Math.sin(0.3 * time + curve); // leans into the curve
        show(centerEast + headingEast * ahead + leftEast * sideways, centerNorth + headingNorth * ahead + leftNorth * sideways,
            ground - HEIGHT - up);
    }

    /** How far a trick is, 0..1, slow at its start and end. */
    private double trick(double start, double length)
    {
        return start < 0 ? 0 : smooth((time - start) / length);
    }

    private static double smooth(double share)
    {
        double t = Math.max(0, Math.min(1, share));
        return t * t * (3 - 2 * t);
    }

    private static double step(double trick)
    {
        return Math.floor(trick * TRICK_STEPS) / TRICK_STEPS * 2 * Math.PI;
    }

    private void show(double worldEast, double worldNorth, double height)
    {
        WorldView world = client.getTopLevelWorldView();
        double cameraX = client.getCameraFpX();
        double cameraY = client.getCameraFpY();
        double cameraZ = client.getCameraFpZ();
        double awayX = worldEast - world.getBaseX() * 128.0 - cameraX;
        double awayY = worldNorth - world.getBaseY() * 128.0 - cameraY;
        double reach = (world.getScene().getDrawDistance() - DRAW_MARGIN) * 128.0 / Math.hypot(awayX, awayY);
        double nearer = Math.min(Math.min(1, reach), Math.min(untilEdge(cameraX, awayX), untilEdge(cameraY, awayY)));
        boolean inside = nearer > 0;
        pose.size = size * nearer;
        LocalPoint place = new LocalPoint((int) Math.round(cameraX + awayX * nearer), (int) Math.round(cameraY + awayY * nearer), world);
        for (FlyingModel part : new FlyingModel[]{glider, pilot})
        {
            if (!inside)
            {
                client.removeRuneLiteObject(part);
                continue;
            }
            part.setLocation(place, world.getPlane());
            part.setZ((int) Math.round(cameraZ + (height - cameraZ) * nearer));
            if (!client.isRuneLiteObjectRegistered(part)) // the game drops them when it loads an area
            {
                client.registerRuneLiteObject(part);
            }
        }
    }

    /** The share of the way that is still inside the loaded area. Below 0 if the camera itself is outside. */
    private static double untilEdge(double camera, double away)
    {
        double edge = away > 0 ? Constants.SCENE_SIZE * 128 - EDGE : EDGE;
        return away == 0 ? 1 : (edge - camera) / away;
    }

    String describe()
    {
        return String.format("wingspan %.1f tiles", glider.span * size / 128) + (pilot.isSurfing() ? ", surfing" : "");
    }
}
