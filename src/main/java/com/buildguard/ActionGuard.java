package com.buildguard;

import java.util.Locale;
import java.util.function.ToIntFunction;
import net.runelite.api.MenuAction;
import net.runelite.api.Skill;

/**
 * Decides whether one click could give XP past a limit. Holds no game state, so it can be tested on its own.
 *
 * <p>Nothing here ever applies to a click on another player: Jagex does not allow plugins to take
 * away attack or cast options in PvP.
 */
final class ActionGuard
{
	// Rough upper bounds for actions that keep giving XP after one click
	static final double SPELL_OFFERING_XP = 3 * 3 * PrayerItems.LARGEST;
	static final double REANIMATION_XP = 1600;
	static final double OFFERING_MINIMUM_XP = 2500;
	static final double CANNON_XP = 4000;
	/** The most one hit on a dummy gives. Dummies only give Attack XP. */
	static final double DUMMY_XP = 50;
	static final double ALTAR_MULTIPLIER = 4;
	/** The Wilderness altar gives 3.5 times XP and saves half the bones; 10 leaves room for luck. */
	static final double CHAOS_MULTIPLIER = 10;

	static final class Click
	{
		MenuAction action;
		boolean itemOp;
		String option = "";
		/** Menu target with colour tags removed. */
		String target = "";
		/** Name of the item whose own menu option was clicked. */
		String itemName;
		/** Name of the item being used on something, and how many of it are carried. */
		String usedItemName;
		int usedItemCount;
		/** Prayer XP if everything offerable in the inventory were buried. */
		double carriedPrayerXp;
		boolean wilderness;
		/** Set when the click picks a skill in the XP lamp window. */
		Skill lampSkill;
	}

	static final class Switches
	{
		boolean bones = true;
		boolean offerings = true;
		boolean lamps = true;
		boolean cannon = true;
		boolean dummy = true;
		boolean skilling = true;
		int biggestLampXp = 100_000;
	}

	static final class Block
	{
		final Skill skill;
		final String reason;

		Block(Skill skill, String reason)
		{
			this.skill = skill;
			this.reason = reason;
		}
	}

	private ActionGuard()
	{
	}

	/** Returns why the click should be cancelled, or null to let it through. */
	static Block check(Click c, Limits limits, ToIntFunction<Skill> xp, Switches on)
	{
		if (c.action == null || isPlayerAction(c.action))
		{
			return null;
		}
		String option = c.option.toLowerCase(Locale.ROOT);
		String target = c.target.toLowerCase(Locale.ROOT);

		if (c.lampSkill != null)
		{
			return on.lamps
				? block(c.lampSkill, on.biggestLampXp, limits, xp, "that lamp or tome choice")
				: null;
		}
		if (on.bones && c.itemOp && (option.equals("bury") || option.equals("scatter")))
		{
			return block(Skill.PRAYER, PrayerItems.xp(c.itemName), limits, xp, option + "ing that");
		}
		if (target.contains("multicannon"))
		{
			boolean feeding = option.equals("fire") || option.equals("load")
				|| (c.usedItemName != null && c.usedItemName.toLowerCase(Locale.ROOT).contains("cannonball"));
			return on.cannon && feeding ? block(Skill.RANGED, CANNON_XP, limits, xp, "firing the cannon") : null;
		}
		if (on.dummy && isObjectOption(c.action) && target.contains("dummy")
			&& (option.equals("attack") || option.equals("hit")))
		{
			return block(Skill.ATTACK, DUMMY_XP, limits, xp, "hitting the dummy");
		}
		if (on.offerings)
		{
			Block offering = checkOffering(c, option, target, limits, xp);
			if (offering != null)
			{
				return offering;
			}
		}
		if (on.skilling)
		{
			SkillActions.Training training = SkillActions.find(c.action, option, target, c.itemOp);
			if (training != null)
			{
				return block(training.skill, training.xp, limits, xp, training.what);
			}
		}
		return null;
	}

	private static Block checkOffering(Click c, String option, String target, Limits limits, ToIntFunction<Skill> xp)
	{
		double multiplier = c.wilderness || target.contains("chaos") ? CHAOS_MULTIPLIER : ALTAR_MULTIPLIER;

		if (c.action == MenuAction.WIDGET_TARGET_ON_GAME_OBJECT && PrayerItems.isOfferable(c.usedItemName)
			&& !target.contains("bank") && !target.contains("deposit"))
		{
			// shards give a fixed amount; the altar multiplier is only for whole bones and ashes
			boolean shards = c.usedItemName.toLowerCase(Locale.ROOT).contains("shard");
			double each = PrayerItems.xp(c.usedItemName) * (shards ? 1 : multiplier);
			double gain = each * Math.max(1, c.usedItemCount);
			Block found = block(Skill.PRAYER, gain, limits, xp, "offering those");
			if (found == null)
			{
				return null;
			}
			int safe = (int) Math.max(0, limits.headroom(Skill.PRAYER, xp.applyAsInt(Skill.PRAYER)) / each);
			return safe == 0 ? found
				: new Block(found.skill, found.reason + " Carry " + safe + " or fewer of them.");
		}
		boolean offerOption = isObjectOption(c.action)
			&& (option.startsWith("offer") || (option.equals("worship") && target.contains("ectofuntus")));
		boolean libation = isObjectOption(c.action) && target.contains("libation bowl");
		if (offerOption || libation)
		{
			double gain = Math.max(OFFERING_MINIMUM_XP, c.carriedPrayerXp * multiplier);
			return block(Skill.PRAYER, gain, limits, xp, "that offering");
		}
		if (target.contains("sinister offering") || target.contains("demonic offering"))
		{
			return block(Skill.PRAYER, SPELL_OFFERING_XP, limits, xp, "that offering spell");
		}
		if (option.equals("reanimate") || (target.contains("reanimation ->") && target.contains("ensouled")))
		{
			return block(Skill.PRAYER, REANIMATION_XP, limits, xp, "reanimating that head");
		}
		return null;
	}

	private static Block block(Skill skill, double gain, Limits limits, ToIntFunction<Skill> xp, String what)
	{
		if (!limits.wouldBreak(skill, xp.applyAsInt(skill), gain))
		{
			return null;
		}
		if (limits.isBlocked(skill))
		{
			return new Block(skill, "Blocked " + what + ": it gives " + skill.getName()
				+ " XP, which you have set to block.");
		}
		return new Block(skill, "Blocked " + what + ": it could take " + skill.getName()
			+ " past your limit of " + limits.cap(skill) + ".");
	}

	static boolean isPlayerAction(MenuAction action)
	{
		return action == MenuAction.WIDGET_TARGET_ON_PLAYER || action.name().startsWith("PLAYER_");
	}

	private static boolean isObjectOption(MenuAction action)
	{
		return action.name().startsWith("GAME_OBJECT_");
	}
}
