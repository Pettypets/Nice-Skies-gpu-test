package com.niceskies;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup("niceskies")
public interface NiceSkiesConfig extends Config
{
    @Range(min = -12, max = 12)
    @ConfigItem(
        keyName = "skyTimeOffset",
        name = "Time Offset (Hours)",
        description = "The sky follows your computer's clock. This moves it by some hours: -2 makes the sunset 2 hours later, and 3 makes it 3 hours earlier.",
        position = 0
    )
    default int skyTimeOffset()
    {
        return 0;
    }

    @Range(min = 0, max = 100)
    @ConfigItem(
        keyName = "nightSkyDepth",
        name = "Night Sky Darkness",
        description = "How dark the sky gets at night. 100 is the darkest.",
        position = 1
    )
    default int nightSkyDepth()
    {
        return 100;
    }
}
