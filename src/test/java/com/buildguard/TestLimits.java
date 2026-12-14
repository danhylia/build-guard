package com.buildguard;

import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Skill;

final class TestLimits
{
	private TestLimits()
	{
	}

	static Limits of(Skill skill, int cap)
	{
		Map<Skill, Integer> caps = new EnumMap<>(Skill.class);
		caps.put(skill, cap);
		return new Limits(caps);
	}
}
