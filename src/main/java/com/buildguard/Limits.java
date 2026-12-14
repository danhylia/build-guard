package com.buildguard;

import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Experience;
import net.runelite.api.Skill;

/** The highest level wanted in each guarded skill. 99 means no limit. */
final class Limits
{
	static final int NO_LIMIT = 99;
	static final Skill[] GUARDED = {
		Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS,
		Skill.RANGED, Skill.MAGIC, Skill.PRAYER
	};

	private final Map<Skill, Integer> caps = new EnumMap<>(Skill.class);

	Limits(Map<Skill, Integer> caps)
	{
		this.caps.putAll(caps);
	}

	int cap(Skill skill)
	{
		return caps.getOrDefault(skill, NO_LIMIT);
	}

	boolean isLimited(Skill skill)
	{
		return cap(skill) < NO_LIMIT;
	}

	/** XP that can still be gained without passing the limit. Negative once it has been passed. */
	double headroom(Skill skill, int currentXp)
	{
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
			if (isLimited(skill))
			{
				text.append(text.length() == 0 ? "" : ", ").append(skill.getName()).append(' ').append(cap(skill));
			}
		}
		return text.toString();
	}
}
