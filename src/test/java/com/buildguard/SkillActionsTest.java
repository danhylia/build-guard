package com.buildguard;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import net.runelite.api.Experience;
import net.runelite.api.MenuAction;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SkillActionsTest
{
	private static Skill skill(MenuAction action, String option, String target)
	{
		return skill(action, option, target, false);
	}

	private static Skill skill(MenuAction action, String option, String target, boolean itemOp)
	{
		SkillActions.Training training = SkillActions.find(action,
			option.toLowerCase(Locale.ROOT), target.toLowerCase(Locale.ROOT), itemOp);
		return training == null ? null : training.skill;
	}

	@Test
	public void recognisesGatheringSkills()
	{
		assertEquals(Skill.WOODCUTTING, skill(MenuAction.GAME_OBJECT_FIRST_OPTION, "Chop down", "Oak tree"));
		assertEquals(Skill.MINING, skill(MenuAction.GAME_OBJECT_FIRST_OPTION, "Mine", "Iron rocks"));
		assertEquals(Skill.FISHING, skill(MenuAction.NPC_FIRST_OPTION, "Net", "Fishing spot"));
		assertEquals(Skill.THIEVING, skill(MenuAction.NPC_THIRD_OPTION, "Pickpocket", "Man"));
		assertEquals(Skill.HUNTER, skill(MenuAction.NPC_FIRST_OPTION, "Catch", "Ruby harvest"));
		assertEquals(Skill.HUNTER, skill(MenuAction.CC_OP, "Lay", "Box trap", true));
		assertEquals(Skill.FARMING, skill(MenuAction.GAME_OBJECT_FIRST_OPTION, "Rake", "Herb patch"));
		assertEquals(Skill.FARMING, skill(MenuAction.WIDGET_TARGET_ON_GAME_OBJECT, "Use", "Ranarr seed -> Herb patch"));
	}

	@Test
	public void recognisesProductionSkills()
	{
		assertEquals(Skill.COOKING, skill(MenuAction.WIDGET_TARGET_ON_GAME_OBJECT, "Use", "Raw shrimps -> Fire"));
		assertEquals(Skill.FIREMAKING, skill(MenuAction.WIDGET_TARGET_ON_WIDGET, "Use", "Tinderbox -> Logs"));
		assertEquals(Skill.FIREMAKING, skill(MenuAction.CC_OP, "Light", "Logs", true));
		assertEquals(Skill.SMITHING, skill(MenuAction.WIDGET_TARGET_ON_GAME_OBJECT, "Use", "Iron ore -> Furnace"));
		assertEquals(Skill.CRAFTING, skill(MenuAction.WIDGET_TARGET_ON_GAME_OBJECT, "Use", "Gold bar -> Furnace"));
		assertEquals(Skill.SMITHING, skill(MenuAction.WIDGET_TARGET_ON_GAME_OBJECT, "Use", "Bronze bar -> Anvil"));
		assertEquals(Skill.CRAFTING, skill(MenuAction.WIDGET_TARGET_ON_WIDGET, "Use", "Chisel -> Uncut sapphire"));
		assertEquals(Skill.FLETCHING, skill(MenuAction.WIDGET_TARGET_ON_WIDGET, "Use", "Knife -> Logs"));
		assertEquals(Skill.HERBLORE, skill(MenuAction.CC_OP, "Clean", "Grimy guam leaf", true));
		assertEquals(Skill.HERBLORE, skill(MenuAction.WIDGET_TARGET_ON_WIDGET, "Use", "Guam leaf -> Vial of water"));
		assertEquals(Skill.RUNECRAFT, skill(MenuAction.GAME_OBJECT_FIRST_OPTION, "Craft-rune", "Altar"));
		assertEquals(Skill.CONSTRUCTION, skill(MenuAction.GAME_OBJECT_FIFTH_OPTION, "Build", "Chair space"));
		assertEquals(Skill.MAGIC, skill(MenuAction.WIDGET_TARGET_ON_WIDGET, "Cast", "High Level Alchemy -> Rune bar"));
	}

	@Test
	public void leavesEverydayClicksAlone()
	{
		assertNull(skill(MenuAction.GAME_OBJECT_FIRST_OPTION, "Climb-up", "Ladder"));
		assertNull(skill(MenuAction.GAME_OBJECT_FIRST_OPTION, "Open", "Door"));
		assertNull(skill(MenuAction.GAME_OBJECT_SECOND_OPTION, "Pick", "Flax"));
		assertNull(skill(MenuAction.NPC_FIRST_OPTION, "Talk-to", "Banker"));
		assertNull(skill(MenuAction.WIDGET_TARGET_ON_GAME_OBJECT, "Use", "Dragon bones -> Bank booth"));
		assertNull(skill(MenuAction.CC_OP, "Drop", "Logs", true));
	}

	@Test
	public void blocksOnlySkillsSetToNoXp()
	{
		Limits noWoodcutting = new Limits(Collections.emptyMap(), EnumSet.of(Skill.WOODCUTTING));
		ActionGuard.Click chop = new ActionGuard.Click();
		chop.action = MenuAction.GAME_OBJECT_FIRST_OPTION;
		chop.option = "Chop down";
		chop.target = "Tree";
		ActionGuard.Block block = ActionGuard.check(chop, noWoodcutting, s -> 0, new ActionGuard.Switches());
		assertNotNull(block);
		assertTrue(block.reason, block.reason.contains("Woodcutting XP"));

		chop.option = "Mine";
		chop.target = "Copper rocks";
		assertNull(ActionGuard.check(chop, noWoodcutting, s -> 0, new ActionGuard.Switches()));

		ActionGuard.Switches off = new ActionGuard.Switches();
		off.skilling = false;
		chop.option = "Chop down";
		chop.target = "Tree";
		assertNull(ActionGuard.check(chop, noWoodcutting, s -> 0, off));
	}

	@Test
	public void castingIsBlockedNearAMagicLimit()
	{
		ActionGuard.Click cast = new ActionGuard.Click();
		cast.action = MenuAction.WIDGET_TARGET_ON_WIDGET;
		cast.option = "Cast";
		cast.target = "High Level Alchemy -> Rune bar";
		Limits magic55 = TestLimits.of(Skill.MAGIC, 55);
		int top = Experience.getXpForLevel(56) - 1;
		assertNull(ActionGuard.check(cast, magic55, s -> top - 1000, new ActionGuard.Switches()));
		assertNotNull(ActionGuard.check(cast, magic55, s -> top - 100, new ActionGuard.Switches()));
	}

	@Test
	public void blockedSkillsAlsoStopLamps()
	{
		ActionGuard.Click lamp = new ActionGuard.Click();
		lamp.action = MenuAction.CC_OP;
		lamp.lampSkill = Skill.MINING;
		Limits noMining = new Limits(Collections.emptyMap(), EnumSet.of(Skill.MINING));
		assertNotNull(ActionGuard.check(lamp, noMining, s -> 0, new ActionGuard.Switches()));
	}
}
