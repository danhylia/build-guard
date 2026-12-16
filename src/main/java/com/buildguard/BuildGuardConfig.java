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

	@ConfigSection(name = "Block all XP", description = "Skills that should gain no XP at all. Clicks that would train them are cancelled.", position = 1, closedByDefault = true)
	String NO_XP = "noXp";

	@ConfigSection(name = "Blocking", description = "Clicks to cancel when they could pass a limit.", position = 2)
	String BLOCKING = "blocking";

	@ConfigSection(name = "Alarm", description = "Flashes the screen red with what is wrong when fighting could train a skill that is full.", position = 3)
	String ALARM = "alarm";

	@ConfigSection(name = "Warnings", description = "Messages that do not cancel anything.", position = 4)
	String WARNINGS = "warnings";

	@ConfigItem(keyName = "perAccount", name = "Separate limits per account", description = "Keep separate limits and blocked skills for each game account. Log in to change an account's limits.", position = -1)
	default boolean perAccount()
	{
		return true;
	}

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

	@ConfigItem(keyName = "noXpAttack", name = "Attack", description = "Block all Attack XP", section = NO_XP, position = 0)
	default boolean noXpAttack()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpStrength", name = "Strength", description = "Block all Strength XP", section = NO_XP, position = 1)
	default boolean noXpStrength()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpDefence", name = "Defence", description = "Block all Defence XP", section = NO_XP, position = 2)
	default boolean noXpDefence()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpHitpoints", name = "Hitpoints", description = "Block all Hitpoints XP", section = NO_XP, position = 8)
	default boolean noXpHitpoints()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpRanged", name = "Ranged", description = "Block all Ranged XP", section = NO_XP, position = 3)
	default boolean noXpRanged()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpPrayer", name = "Prayer", description = "Block all Prayer XP", section = NO_XP, position = 4)
	default boolean noXpPrayer()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpMagic", name = "Magic", description = "Block all Magic XP", section = NO_XP, position = 5)
	default boolean noXpMagic()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpRunecraft", name = "Runecraft", description = "Block all Runecraft XP", section = NO_XP, position = 6)
	default boolean noXpRunecraft()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpConstruction", name = "Construction", description = "Block all Construction XP", section = NO_XP, position = 7)
	default boolean noXpConstruction()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpAgility", name = "Agility", description = "Block all Agility XP", section = NO_XP, position = 9)
	default boolean noXpAgility()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpHerblore", name = "Herblore", description = "Block all Herblore XP", section = NO_XP, position = 10)
	default boolean noXpHerblore()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpThieving", name = "Thieving", description = "Block all Thieving XP", section = NO_XP, position = 11)
	default boolean noXpThieving()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpCrafting", name = "Crafting", description = "Block all Crafting XP", section = NO_XP, position = 12)
	default boolean noXpCrafting()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpFletching", name = "Fletching", description = "Block all Fletching XP", section = NO_XP, position = 13)
	default boolean noXpFletching()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpSlayer", name = "Slayer", description = "Block all Slayer XP", section = NO_XP, position = 14)
	default boolean noXpSlayer()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpHunter", name = "Hunter", description = "Block all Hunter XP", section = NO_XP, position = 15)
	default boolean noXpHunter()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpMining", name = "Mining", description = "Block all Mining XP", section = NO_XP, position = 16)
	default boolean noXpMining()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpSmithing", name = "Smithing", description = "Block all Smithing XP", section = NO_XP, position = 17)
	default boolean noXpSmithing()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpFishing", name = "Fishing", description = "Block all Fishing XP", section = NO_XP, position = 18)
	default boolean noXpFishing()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpCooking", name = "Cooking", description = "Block all Cooking XP", section = NO_XP, position = 19)
	default boolean noXpCooking()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpFiremaking", name = "Firemaking", description = "Block all Firemaking XP", section = NO_XP, position = 20)
	default boolean noXpFiremaking()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpWoodcutting", name = "Woodcutting", description = "Block all Woodcutting XP", section = NO_XP, position = 21)
	default boolean noXpWoodcutting()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpFarming", name = "Farming", description = "Block all Farming XP", section = NO_XP, position = 22)
	default boolean noXpFarming()
	{
		return false;
	}

	@ConfigItem(keyName = "noXpSailing", name = "Sailing", description = "Block all Sailing XP", section = NO_XP, position = 23)
	default boolean noXpSailing()
	{
		return false;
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

	@ConfigItem(keyName = "blockSkilling", name = "Skilling actions", description = "Chopping, mining, fishing, casting, \"how many?\" windows and other clicks that train a skill set to no XP, or Magic near its limit", section = BLOCKING, position = 6)
	default boolean blockSkilling()
	{
		return true;
	}

	@ConfigItem(keyName = "blockCombat", name = "Attacking", description = "Attacking or casting on monsters when your attack style trains a skill set to no XP or within 2,000 XP of its limit, and during a Slayer task if Slayer is set to no XP", section = BLOCKING, position = 7)
	default boolean blockCombat()
	{
		return true;
	}

	@ConfigItem(keyName = "retaliateAlarm", name = "Auto-retaliate", description = "Alarm when auto-retaliate is on and fighting back would train a skill that is full, Hitpoints included", section = ALARM, position = 0)
	default boolean retaliateAlarm()
	{
		return true;
	}

	@ConfigItem(keyName = "styleAlarm", name = "Attack style", description = "Alarm when a style, weapon or autocast change leaves you on a style that trains a skill that is full", section = ALARM, position = 1)
	default boolean styleAlarm()
	{
		return true;
	}

	@ConfigItem(keyName = "alarmMarginXp", name = "Full when this close (XP)", description = "A skill set to block all XP, or this close to its limit, counts as full", section = ALARM, position = 2)
	default int alarmMarginXp()
	{
		return 2000;
	}

	@ConfigItem(keyName = "flashScreen", name = "Flash the screen", description = "Pulse the red. Off keeps it steady.", section = ALARM, position = 3)
	default boolean flashScreen()
	{
		return true;
	}

	@Range(min = 1, max = 60)
	@ConfigItem(keyName = "alarmSeconds", name = "Show for (seconds)", description = "How long the alarm stays on screen. It goes away sooner once the problem is fixed.", section = ALARM, position = 4)
	default int alarmSeconds()
	{
		return 8;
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
