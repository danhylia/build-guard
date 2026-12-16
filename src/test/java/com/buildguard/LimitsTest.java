package com.buildguard;

import java.util.Collections;
import java.util.EnumSet;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LimitsTest
{
	@Test
	public void allowsXpUpToTheLastPointOfTheChosenLevel()
	{
		Limits limits = TestLimits.of(Skill.ATTACK, 60);
		int lastXp = Experience.getXpForLevel(61) - 1;
		assertFalse(limits.wouldBreak(Skill.ATTACK, lastXp - 100, 100));
		assertTrue(limits.wouldBreak(Skill.ATTACK, lastXp - 100, 101));
	}

	@Test
	public void unlimitedSkillsNeverBreak()
	{
		Limits limits = TestLimits.of(Skill.ATTACK, 60);
		assertFalse(limits.wouldBreak(Skill.PRAYER, 0, 1_000_000));
		assertFalse(TestLimits.of(Skill.PRAYER, 99).wouldBreak(Skill.PRAYER, 13_000_000, 1_000_000));
	}

	@Test
	public void onceOverTheLimitEverythingBreaks()
	{
		assertTrue(TestLimits.of(Skill.DEFENCE, 1).wouldBreak(Skill.DEFENCE, 5000, 1));
	}

	@Test
	public void describesOnlyTheLimitedSkills()
	{
		assertEquals("Prayer 1", TestLimits.of(Skill.PRAYER, 1).describe());
		assertEquals("", TestLimits.of(Skill.PRAYER, 99).describe());
	}

	@Test
	public void aBlockedSkillAllowsNoXpAtAll()
	{
		Limits limits = new Limits(Collections.emptyMap(), EnumSet.of(Skill.WOODCUTTING));
		assertTrue(limits.wouldBreak(Skill.WOODCUTTING, 0, 1));
		assertTrue(limits.wouldBreak(Skill.WOODCUTTING, 13_000_000, 1));
		assertFalse(limits.wouldBreak(Skill.MINING, 0, 1_000_000));
	}

	@Test
	public void describesBlockedSkillsAfterTheLimits()
	{
		Limits limits = new Limits(Collections.singletonMap(Skill.DEFENCE, 1), EnumSet.of(Skill.MINING, Skill.ATTACK));
		assertEquals("Defence 1; no XP in Attack, Mining", limits.describe());
	}
}
