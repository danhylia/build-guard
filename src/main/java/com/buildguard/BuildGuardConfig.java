package com.buildguard;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(BuildGuardConfig.GROUP)
public interface BuildGuardConfig extends Config
{
	String GROUP = "buildguard";

	@ConfigSection(name = "Level limits", description = "The highest level you want in each skill. 99 means no limit.", position = 0)
	String LIMITS = "limits";

	@ConfigSection(name = "Blocking", description = "Clicks to cancel when they could pass a limit.", position = 1)
	String BLOCKING = "blocking";

	@ConfigSection(name = "Warnings", description = "Messages that do not cancel anything.", position = 2)
	String WARNINGS = "warnings";

	@Range(min = 1, max = 99)
	@ConfigItem(keyName = "attack", name = "Attack", description = "99 means no limit", section = LIMITS, position = 0)
	default int attack()
	{
		return Limits.NO_LIMIT;
	}

	@Range(min = 1, max = 99)
	@ConfigItem(keyName = "strength", name = "Strength", description = "99 means no limit", section = LIMITS, position = 1)
	default int strength()
	{
		return Limits.NO_LIMIT;
	}

	@Range(min = 1, max = 99)
	@ConfigItem(keyName = "defence", name = "Defence", description = "99 means no limit", section = LIMITS, position = 2)
	default int defence()
	{
		return Limits.NO_LIMIT;
	}

	@Range(min = 10, max = 99)
	@ConfigItem(keyName = "hitpoints", name = "Hitpoints", description = "99 means no limit", section = LIMITS, position = 3)
	default int hitpoints()
	{
		return Limits.NO_LIMIT;
	}

	@Range(min = 1, max = 99)
	@ConfigItem(keyName = "ranged", name = "Ranged", description = "99 means no limit", section = LIMITS, position = 4)
	default int ranged()
	{
		return Limits.NO_LIMIT;
	}

	@Range(min = 1, max = 99)
	@ConfigItem(keyName = "magic", name = "Magic", description = "99 means no limit", section = LIMITS, position = 5)
	default int magic()
	{
		return Limits.NO_LIMIT;
	}

	@Range(min = 1, max = 99)
	@ConfigItem(keyName = "prayer", name = "Prayer", description = "99 means no limit", section = LIMITS, position = 6)
	default int prayer()
	{
		return Limits.NO_LIMIT;
	}

	@ConfigItem(keyName = "blockBones", name = "Bury and scatter", description = "Bones and ashes", section = BLOCKING, position = 0)
	default boolean blockBones()
	{
		return true;
	}

	@ConfigItem(keyName = "blockOfferings", name = "Altars and offerings", description = "Altars, offering spells and reanimation", section = BLOCKING, position = 1)
	default boolean blockOfferings()
	{
		return true;
	}

	@ConfigItem(keyName = "blockLamps", name = "Lamp skill choice", description = "XP lamps and tomes", section = BLOCKING, position = 2)
	default boolean blockLamps()
	{
		return true;
	}

	@ConfigItem(keyName = "biggestLamp", name = "Biggest lamp (XP)", description = "A lamp skill is blocked if a lamp this big would pass its limit", section = BLOCKING, position = 3)
	default int biggestLamp()
	{
		return 100_000;
	}

	@ConfigItem(keyName = "blockCannon", name = "Cannon", description = "Firing or loading a dwarf multicannon", section = BLOCKING, position = 4)
	default boolean blockCannon()
	{
		return true;
	}

	@ConfigItem(keyName = "blockDummy", name = "Combat dummy", description = "Hitting a combat dummy", section = BLOCKING, position = 5)
	default boolean blockDummy()
	{
		return true;
	}

	@ConfigItem(keyName = "questWarnings", name = "Quest warnings", description = "Warn when a quest reward would pass a limit", section = WARNINGS, position = 0)
	default boolean questWarnings()
	{
		return true;
	}

	@ConfigItem(keyName = "nearLimitXp", name = "Warn when this close (XP)", description = "0 turns it off", section = WARNINGS, position = 1)
	default int nearLimitXp()
	{
		return 1000;
	}
}
