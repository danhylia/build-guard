package com.buildguard;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Experience;
import net.runelite.api.Skill;

/**
 * The highest level wanted in each capped skill (99 means no limit), and the skills where no XP
 * should be gained at all.
 */
final class Limits
{
	static final int NO_LIMIT = 99;
	/** Skills that have a level limit setting. */
	static final Skill[] GUARDED = {
		Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS,
		Skill.RANGED, Skill.MAGIC, Skill.PRAYER
	};

	private final Map<Skill, Integer> caps = new EnumMap<>(Skill.class);
	private final Set<Skill> blocked = EnumSet.noneOf(Skill.class);

	Limits(Map<Skill, Integer> caps)
	{
		this(caps, EnumSet.noneOf(Skill.class));
	}

	Limits(Map<Skill, Integer> caps, Set<Skill> blocked)
	{
		this.caps.putAll(caps);
		this.blocked.addAll(blocked);
	}

	int cap(Skill skill)
	{
		return caps.getOrDefault(skill, NO_LIMIT);
	}

	/** True when every XP gain in this skill should be stopped. */
	boolean isBlocked(Skill skill)
	{
		return blocked.contains(skill);
	}

	boolean isLimited(Skill skill)
	{
		return isBlocked(skill) || cap(skill) < NO_LIMIT;
	}

	/** XP that can still be gained without passing the limit. Negative once it has been passed. */
	double headroom(Skill skill, int currentXp)
	{
		if (isBlocked(skill))
		{
			return 0;
		}
		if (!isLimited(skill))
		{
			return Double.MAX_VALUE;
		}
		return Experience.getXpForLevel(cap(skill) + 1) - 1 - currentXp;
	}

	boolean wouldBreak(Skill skill, int currentXp, double gain)
	{
		return isLimited(skill) && gain > headroom(skill, currentXp);
	}

	String describe()
	{
		StringBuilder text = new StringBuilder();
		for (Skill skill : GUARDED)
		{
			if (!isBlocked(skill) && isLimited(skill))
			{
				text.append(text.length() == 0 ? "" : ", ").append(skill.getName()).append(' ').append(cap(skill));
			}
		}
		StringBuilder none = new StringBuilder();
		for (Skill skill : blocked)
		{
			none.append(none.length() == 0 ? "" : ", ").append(skill.getName());
		}
		if (none.length() > 0)
		{
			text.append(text.length() == 0 ? "" : "; ").append("no XP in ").append(none);
		}
		return text.toString();
	}
}
