package com.niceskies.sky;

import java.time.LocalTime;

/** The sky's own clock: the computer's time, moved by the Time Offset. */
public class SkyClock
{
    /** 0 up to 24. */
    public double hour(int offsetHours)
    {
        return LocalTime.now().plusHours(offsetHours).toNanoOfDay() / 3600e9;
    }
}
