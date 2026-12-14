package com.buildguard;

import java.util.function.ToIntFunction;
import net.runelite.api.Experience;
import net.runelite.api.MenuAction;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ActionGuardTest
{
	private static final ToIntFunction<Skill> NO_XP = skill -> 0;
	private final ActionGuard.Switches on = new ActionGuard.Switches();
	private final Limits prayerOne = TestLimits.of(Skill.PRAYER, 1);

	private static ActionGuard.Click click(MenuAction action, String option, String target)
	{
		ActionGuard.Click c = new ActionGuard.Click();
		c.action = action;
		c.option = option;
		c.target = target;
		return c;
	}

	private static ActionGuard.Click bury(String bones)
	{
		ActionGuard.Click c = click(MenuAction.CC_OP, "Bury", bones);
		c.itemOp = true;
		c.itemName = bones;
		return c;
	}

	private static ActionGuard.Click useOn(String item, int count, String object)
	{
		ActionGuard.Click c = click(MenuAction.WIDGET_TARGET_ON_GAME_OBJECT, "Use", item + " -> " + object);
		c.usedItemName = item;
		c.usedItemCount = count;
		return c;
	}

	private ActionGuard.Block check(ActionGuard.Click c, Limits limits, ToIntFunction<Skill> xp)
	{
		return ActionGuard.check(c, limits, xp, on);
	}

	@Test
	public void buryingIsBlockedOnlyWhenItWouldPassTheLimit()
	{
		// level 1 holds up to 82 XP
		assertNull(check(bury("Bones"), prayerOne, NO_XP));
		assertNotNull(check(bury("Bones"), prayerOne, skill -> 80));
		assertNotNull(check(bury("Dragon bones"), prayerOne, skill -> 20));
		assertNull(check(bury("Dragon bones"), TestLimits.of(Skill.PRAYER, 99), NO_XP));
	}

	@Test
	public void unknownBonesAreTreatedAsTheBiggest()
	{
		assertNotNull(check(bury("Some new bones"), prayerOne, NO_XP));
	}

	@Test
	public void altarUseCountsTheWholeInventoryAndSaysHowManyAreSafe()
	{
		Limits prayer31 = TestLimits.of(Skill.PRAYER, 31);
		int almost = Experience.getXpForLevel(32) - 1 - 1000;
		// 28 big bones at 4x is 1,680 XP; 16 of them fit in 1,000
		ActionGuard.Block block = check(useOn("Big bones", 28, "Altar"), prayer31, skill -> almost);
		assertTrue(block.reason, block.reason.contains("16 or fewer"));
		assertNull(check(useOn("Big bones", 16, "Altar"), prayer31, skill -> almost));
		assertNotNull(check(useOn("Big bones", 16, "Chaos altar"), prayer31, skill -> almost));
	}

	@Test
	public void bankingBonesIsNotBlocked()
	{
		assertNull(check(useOn("Dragon bones", 28, "Bank deposit box"), prayerOne, NO_XP));
		assertNull(check(useOn("Dragon bones", 28, "Bank chest"), prayerOne, NO_XP));
		assertNull(check(useOn("Ashes", 28, "Altar"), prayerOne, NO_XP));
	}

	@Test
	public void offeringOptionsAndSpellsAreBlocked()
	{
		assertNotNull(check(click(MenuAction.GAME_OBJECT_FIRST_OPTION, "Offer", "Shrine"), prayerOne, NO_XP));
		assertNotNull(check(click(MenuAction.GAME_OBJECT_FIRST_OPTION, "Worship", "Ectofuntus"), prayerOne, NO_XP));
		assertNotNull(check(click(MenuAction.CC_OP, "Cast", "Sinister Offering"), prayerOne, NO_XP));
		assertNotNull(check(click(MenuAction.CC_OP, "Reanimate", "Ensouled dog head"), prayerOne, NO_XP));
		assertNotNull(check(click(MenuAction.WIDGET_TARGET_ON_WIDGET, "Cast",
			"Basic Reanimation -> Ensouled goblin head"), prayerOne, NO_XP));
		assertNull(check(click(MenuAction.GAME_OBJECT_FIRST_OPTION, "Pray", "Altar"), prayerOne, NO_XP));
	}

	@Test
	public void lampSkillIsBlockedByLampSize()
	{
		ActionGuard.Click c = click(MenuAction.CC_OP, "Select", "");
		c.lampSkill = Skill.DEFENCE;
		assertNotNull(check(c, TestLimits.of(Skill.DEFENCE, 45), NO_XP));
		c.lampSkill = Skill.ATTACK;
		assertNull(check(c, TestLimits.of(Skill.DEFENCE, 45), NO_XP));
	}

	@Test
	public void cannonIsBlockedNearARangedLimit()
	{
		Limits ranged = TestLimits.of(Skill.RANGED, 1);
		assertNotNull(check(click(MenuAction.GAME_OBJECT_FIRST_OPTION, "Fire", "Dwarf multicannon"), ranged, NO_XP));
		assertNotNull(check(useOn("Steel cannonball", 100, "Dwarf multicannon"), ranged, NO_XP));
		assertNull(check(click(MenuAction.GAME_OBJECT_SECOND_OPTION, "Pick-up", "Dwarf multicannon"), ranged, NO_XP));
	}

	@Test
	public void dummiesOnlyMatterForAttack()
	{
		ActionGuard.Click hit = click(MenuAction.GAME_OBJECT_FIRST_OPTION, "Hit", "Dummy");
		assertNull(check(hit, TestLimits.of(Skill.DEFENCE, 1), NO_XP));
		assertNotNull(check(hit, TestLimits.of(Skill.ATTACK, 1), skill -> 50));
	}

	@Test
	public void nothingDoneToAnotherPlayerIsEverBlocked()
	{
		Limits all = TestLimits.of(Skill.PRAYER, 1);
		for (MenuAction action : MenuAction.values())
		{
			if (action.name().startsWith("PLAYER_") || action == MenuAction.WIDGET_TARGET_ON_PLAYER)
			{
				assertNull(check(click(action, "Offer", "Sinister Offering"), all, NO_XP));
			}
		}
	}

	@Test
	public void switchesTurnBlockingOff()
	{
		on.bones = false;
		on.offerings = false;
		assertNull(check(bury("Dragon bones"), prayerOne, NO_XP));
		assertNull(check(useOn("Dragon bones", 28, "Altar"), prayerOne, NO_XP));
	}
}
