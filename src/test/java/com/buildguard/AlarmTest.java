package com.buildguard;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AlarmTest
{
	private static final Skill[] LONGRANGE = {Skill.RANGED, Skill.DEFENCE, Skill.HITPOINTS};
	private static final Skill[] RAPID = {Skill.RANGED, Skill.HITPOINTS};

	private static Alarm.State state(String name, Skill[] skills, boolean retaliate)
	{
		Alarm.State state = new Alarm.State();
		state.styleName = name;
		state.styleSkills = skills;
		state.autoRetaliate = retaliate;
		return state;
	}

	private static String problem(Alarm.State state, Limits limits)
	{
		return Alarm.problem(state, limits, skill -> 0, new Alarm.Settings());
	}

	@Test
	public void namesTheStyleAndTheSkillLeftNearItsLimit()
	{
		String text = problem(state("Longrange", LONGRANGE, false), TestLimits.of(Skill.DEFENCE, 1));
		assertEquals("Your Longrange style trains Defence, with only 82 XP left before you pass 1."
			+ " Change style before you attack.", text);
	}

	@Test
	public void saysWhenASkillIsBlocked()
	{
		Limits limits = new Limits(new EnumMap<>(Skill.class), EnumSet.of(Skill.DEFENCE));
		String text = problem(state("Longrange", LONGRANGE, false), limits);
		assertTrue(text, text.contains("Defence, which you set to block all XP"));
	}

	@Test
	public void staysQuietOnASafeStyle()
	{
		assertNull(problem(state("Rapid", RAPID, true), TestLimits.of(Skill.DEFENCE, 1)));
	}

	@Test
	public void staysQuietFarFromTheLimit()
	{
		assertNull(problem(state("Longrange", LONGRANGE, true), TestLimits.of(Skill.DEFENCE, 60)));
	}

	@Test
	public void autoRetaliateOnABadStyleSaysToTurnItOff()
	{
		String text = problem(state("Longrange", LONGRANGE, true), TestLimits.of(Skill.DEFENCE, 1));
		assertTrue(text, text.startsWith("Auto-retaliate is on, and fighting back on Longrange trains Defence"));
		assertTrue(text, text.endsWith("Turn auto-retaliate off or change style."));
	}

	@Test
	public void hitpointsOnlyMattersForAutoRetaliate()
	{
		Limits tenHp = TestLimits.of(Skill.HITPOINTS, 10);
		assertNull(problem(state("Rapid", RAPID, false), tenHp));
		String text = problem(state("Rapid", RAPID, true), tenHp);
		assertTrue(text, text.contains("trains Hitpoints"));
		assertTrue(text, text.endsWith("Turn auto-retaliate off."));
	}

	@Test
	public void autoRetaliateWithAnUnknownStyleStillChecksHitpoints()
	{
		String text = problem(state(null, null, true), TestLimits.of(Skill.HITPOINTS, 10));
		assertTrue(text, text.contains("fighting back on any style trains Hitpoints"));
	}

	@Test
	public void listsEverySkillThatIsFull()
	{
		Map<Skill, Integer> caps = new EnumMap<>(Skill.class);
		caps.put(Skill.ATTACK, 1);
		caps.put(Skill.STRENGTH, 1);
		caps.put(Skill.DEFENCE, 1);
		String text = problem(state("Controlled", new Skill[]{Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE,
			Skill.HITPOINTS}, false), new Limits(caps));
		assertTrue(text, text.contains("Attack, with only 82 XP left before you pass 1; Strength"));
		assertTrue(text, text.contains("; and Defence"));
	}

	@Test
	public void checksCanBeSwitchedOff()
	{
		Alarm.Settings off = new Alarm.Settings();
		off.retaliate = false;
		off.style = false;
		assertNull(Alarm.problem(state("Longrange", LONGRANGE, true), TestLimits.of(Skill.DEFENCE, 1),
			skill -> 0, off));
	}
}
