package com.buildguard;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.runelite.api.Skill;

/**
 * Works out what the alarm should say: when auto-retaliate is on and fighting back would train a
 * skill that is full, or when the selected attack style trains one.
 */
final class Alarm
{
	/** What the alarm needs to know about the game right now. */
	static final class State
	{
		/** The selected style's name, or null if it can't be told. */
		String styleName;
		/** Skills the selected style trains, Hitpoints included, or null if they can't be told. */
		Skill[] styleSkills;
		boolean autoRetaliate;
	}

	/** Which checks are switched on, and how close to a limit counts as full. */
	static final class Settings
	{
		boolean retaliate = true;
		boolean style = true;
		double marginXp = ActionGuard.COMBAT_XP;
	}

	/** What is wrong, in words, and which settings in the combat tab need changing. */
	static final class Result
	{
		final String text;
		/** Auto-retaliate needs turning off. */
		final boolean retaliate;
		/** The selected style trains a full skill other than Hitpoints. */
		final boolean style;

		Result(String text, boolean retaliate, boolean style)
		{
			this.text = text;
			this.retaliate = retaliate;
			this.style = style;
		}
	}

	private Alarm()
	{
	}

	/** The problem in words, or null if there is none. */
	static String problem(State state, Limits limits, ToIntFunction<Skill> xp, Settings settings)
	{
		Result result = check(state, limits, xp, settings);
		return result == null ? null : result.text;
	}

	/** True when a style that trains these skills trains nothing full, Hitpoints aside. */
	static boolean safe(Skill[] skills, Limits limits, ToIntFunction<Skill> xp, Settings settings)
	{
		return skills != null && full(skills, false, limits, xp, settings.marginXp).isEmpty();
	}

	/** What is wrong, or null if nothing is. */
	static Result check(State state, Limits limits, ToIntFunction<Skill> xp, Settings settings)
	{
		boolean badStyle = state.styleSkills != null && !safe(state.styleSkills, limits, xp, settings);
		if (settings.retaliate && state.autoRetaliate)
		{
			// every style trains Hitpoints, so fighting back is a risk even if the style can't be told
			Skill[] skills = state.styleSkills == null ? new Skill[]{Skill.HITPOINTS} : state.styleSkills;
			List<String> full = full(skills, true, limits, xp, settings.marginXp);
			if (!full.isEmpty())
			{
				return new Result("Auto-retaliate is on, and fighting back " + style(state) + " trains " + join(full)
					+ ". Turn auto-retaliate off" + (badStyle ? " or change style." : "."), true, badStyle);
			}
		}
		if (settings.style && state.styleSkills != null)
		{
			// Hitpoints is left out here: every style trains it, so changing style can't help
			List<String> full = full(state.styleSkills, false, limits, xp, settings.marginXp);
			if (!full.isEmpty())
			{
				return new Result("Your " + (state.styleName == null ? "attack style" : state.styleName + " style")
					+ " trains " + join(full) + ". Change style before you attack.", false, true);
			}
		}
		return null;
	}

	private static String style(State state)
	{
		if (state.styleSkills == null)
		{
			return "on any style";
		}
		return state.styleName == null ? "on your style" : "on " + state.styleName;
	}

	private static List<String> full(Skill[] skills, boolean hitpoints, Limits limits, ToIntFunction<Skill> xp,
		double margin)
	{
		List<String> found = new ArrayList<>();
		for (Skill skill : skills)
		{
			if (skill == Skill.HITPOINTS && !hitpoints)
			{
				continue;
			}
			String reason = reason(skill, limits, xp.applyAsInt(skill), margin);
			if (reason != null)
			{
				found.add(reason);
			}
		}
		return found;
	}

	/** Why this skill counts as full, or null if it doesn't. */
	static String reason(Skill skill, Limits limits, int currentXp, double margin)
	{
		if (limits.isBlocked(skill))
		{
			return skill.getName() + ", which you set to block all XP";
		}
		if (!limits.isLimited(skill))
		{
			return null;
		}
		double left = limits.headroom(skill, currentXp);
		if (left < 0)
		{
			return skill.getName() + ", which is already past your limit of " + limits.cap(skill);
		}
		if (left < margin)
		{
			return String.format("%s, with only %,d XP left before you pass %d", skill.getName(), (int) left,
				limits.cap(skill));
		}
		return null;
	}

	private static String join(List<String> parts)
	{
		if (parts.size() == 1)
		{
			return parts.get(0);
		}
		return String.join("; ", parts.subList(0, parts.size() - 1)) + "; and " + parts.get(parts.size() - 1);
	}
}
