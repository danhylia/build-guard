package com.buildguard;

import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Quest warnings, near-limit alerts and the side panel, with the game client faked. */
public class BuildGuardTickTest
{
	/** What the game's quest status script returns for a quest not yet started. */
	private static final int NOT_STARTED = 1;
	private static final int IN_PROGRESS = 0;

	private final BuildGuardPlugin plugin = new BuildGuardPlugin();
	private final int[] questStatus = {NOT_STARTED};

	@Before
	public void setUp()
	{
		plugin.client = mock(Client.class);
		plugin.chatMessageManager = mock(ChatMessageManager.class);
		plugin.overlay = new BuildGuardOverlay();
		plugin.alarmOverlay = new AlarmOverlay(plugin.client);
		plugin.panel = new BuildGuardPanel();
		plugin.quests = QuestXp.load();
		plugin.config = new BuildGuardConfig()
		{
			@Override
			public int prayer()
			{
				return 31;
			}
		};
		when(plugin.client.getIntStack()).thenReturn(questStatus);
	}

	private void ticks(int count)
	{
		for (int i = 0; i < count; i++)
		{
			plugin.onGameTick(new GameTick());
		}
	}

	private String said()
	{
		ArgumentCaptor<QueuedMessage> messages = ArgumentCaptor.forClass(QueuedMessage.class);
		verify(plugin.chatMessageManager, atLeast(0)).queue(messages.capture());
		StringBuilder all = new StringBuilder();
		messages.getAllValues().forEach(m -> all.append(m.getRuneLiteFormattedMessage()).append('\n'));
		return all.toString();
	}

	private void xp(Skill skill, int xp)
	{
		plugin.onStatChanged(new StatChanged(skill, xp, 1, 1));
	}

	@Test
	public void saysWhatItIsWatchingAfterLogin()
	{
		ticks(3);
		assertTrue(said(), said().contains("watching: Prayer 31"));
	}

	@Test
	public void warnsWhenADangerousQuestIsOpenInTheJournal()
	{
		// a limit of 31 allows 16,455 XP, so 15,600 leaves less than Priest in Peril gives
		when(plugin.client.getSkillExperience(Skill.PRAYER)).thenReturn(15_600);
		Widget title = mock(Widget.class);
		when(title.getText()).thenReturn("<col=7f0000>Priest in Peril</col>");
		when(plugin.client.getWidget(InterfaceID.Questjournal.TITLE)).thenReturn(title);
		ticks(3);
		assertTrue(said(), said().contains("Don't finish Priest in Peril"));
	}

	@Test
	public void warnsWhenADangerousQuestShowsAsStarted()
	{
		when(plugin.client.getSkillExperience(Skill.PRAYER)).thenReturn(15_600);
		questStatus[0] = IN_PROGRESS;
		ticks(10);
		assertTrue(said(), said().contains("Don't finish Priest in Peril"));
	}

	@Test
	public void listsUnsafeQuestsInTheSidePanel()
	{
		when(plugin.client.getSkillExperience(Skill.PRAYER)).thenReturn(15_600);
		String text = plugin.panelText(plugin.limits());
		assertTrue(text, text.contains("DON'T FINISH THESE"));
		assertTrue(text, text.contains("Priest in Peril (Prayer)"));
		assertTrue(text, text.contains("SAFE UNDER YOUR LIMITS"));
	}

	@Test
	public void warnsWhenTrainingGetsClose()
	{
		xp(Skill.PRAYER, 15_000);
		xp(Skill.PRAYER, 15_600);
		assertTrue(said(), said().contains("Prayer XP left before you pass 31"));
	}

	@Test
	public void warnsAboutABonecrusherNearTheLimit()
	{
		when(plugin.client.getSkillExperience(Skill.PRAYER)).thenReturn(15_600);
		net.runelite.api.ItemContainer worn = mock(net.runelite.api.ItemContainer.class);
		when(worn.getItems()).thenReturn(new net.runelite.api.Item[]{new net.runelite.api.Item(22986, 1)});
		net.runelite.api.ItemComposition item = mock(net.runelite.api.ItemComposition.class);
		when(item.getName()).thenReturn("Bonecrusher necklace");
		when(plugin.client.getItemContainer(net.runelite.api.gameval.InventoryID.WORN)).thenReturn(worn);
		when(plugin.client.getItemDefinition(22986)).thenReturn(item);
		ticks(10);
		assertTrue(said(), said().contains("can't be blocked"));
	}

	@Test
	public void flashesWhenAutoRetaliateWouldTrainABlockedSkill()
	{
		plugin.config = new BuildGuardConfig()
		{
			@Override
			public boolean noXpHitpoints()
			{
				return true;
			}
		};
		// auto-retaliate's setting is 0 when it is on, which is what the faked client returns
		ticks(3);
		assertTrue(said(), said().contains("Auto-retaliate is on, and fighting back on any style trains Hitpoints"));
		assertTrue(plugin.alarmOverlay.showing());
		// the combat tab is closed, so its button is outlined
		assertTrue(plugin.alarmOverlay.highlighted().containsKey(InterfaceID.Toplevel.STONE0));
	}

	@Test
	public void outlinesTheAutoRetaliateButtonWhenTheCombatTabIsOpen()
	{
		plugin.config = new BuildGuardConfig()
		{
			@Override
			public boolean noXpHitpoints()
			{
				return true;
			}
		};
		Widget combatTab = mock(Widget.class);
		when(plugin.client.getWidget(InterfaceID.CombatInterface.UNIVERSE)).thenReturn(combatTab);
		ticks(3);
		assertTrue(plugin.alarmOverlay.highlighted().toString(),
			java.awt.Color.RED.equals(plugin.alarmOverlay.highlighted().get(InterfaceID.CombatInterface.RETALIATE)));
		assertTrue(!plugin.alarmOverlay.highlighted().containsKey(InterfaceID.Toplevel.STONE0));
	}

	@Test
	public void alarmClearsOnceAutoRetaliateIsOff()
	{
		plugin.config = new BuildGuardConfig()
		{
			@Override
			public boolean noXpHitpoints()
			{
				return true;
			}
		};
		ticks(3);
		when(plugin.client.getVarpValue(net.runelite.api.gameval.VarPlayerID.OPTION_NODEF)).thenReturn(1);
		ticks(1);
		assertTrue(!plugin.alarmOverlay.showing());
		assertTrue(plugin.alarmOverlay.highlighted().isEmpty());
	}
}
