package com.buildguard;

import java.util.List;
import net.runelite.api.Quest;
import net.runelite.api.Skill;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class QuestXpTest
{
	// loading fails outright if a quest or skill name in the file does not exist in RuneLite
	private final List<QuestXp> rows = QuestXp.load();

	private QuestXp.Verdict verdict(Quest quest, Limits limits)
	{
		return rows.stream()
			.filter(row -> row.quest == quest)
			.map(row -> row.verdict(limits, skill -> 0))
			.max(Enum::compareTo)
			.orElse(QuestXp.Verdict.SAFE);
	}

	@Test
	public void everyRowLoads()
	{
		assertEquals(101, rows.size());
		assertTrue(rows.stream().allMatch(row -> row.type == QuestXp.Type.CHOICE || !row.xp.isEmpty()));
	}

	@Test
	public void flagsRewardsThatWouldPassALimit()
	{
		assertEquals(QuestXp.Verdict.BREAKS, verdict(Quest.PRIEST_IN_PERIL, TestLimits.of(Skill.PRAYER, 1)));
		assertEquals(QuestXp.Verdict.SAFE, verdict(Quest.PRIEST_IN_PERIL, TestLimits.of(Skill.PRAYER, 43)));
		assertEquals(QuestXp.Verdict.BREAKS, verdict(Quest.WATERFALL_QUEST, TestLimits.of(Skill.ATTACK, 1)));
		assertEquals(QuestXp.Verdict.SAFE, verdict(Quest.WATERFALL_QUEST, TestLimits.of(Skill.DEFENCE, 1)));
	}

	@Test
	public void xpClaimedAfterwardsDoesNotMakeTheQuestUnsafe()
	{
		assertEquals(QuestXp.Verdict.DONT_CLAIM, verdict(Quest.MONKEY_MADNESS_I, TestLimits.of(Skill.DEFENCE, 1)));
	}

	@Test
	public void titlesMatchDespitePunctuationAndCase()
	{
		assertEquals(QuestXp.normalise("Priest in Peril"), QuestXp.normalise("PRIEST IN PERIL "));
	}
}
