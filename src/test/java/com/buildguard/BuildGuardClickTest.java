package com.buildguard;

import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Skill;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.chat.ChatMessageManager;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Runs a click through the plugin itself, with the game client faked. */
public class BuildGuardClickTest
{
	private final BuildGuardPlugin plugin = new BuildGuardPlugin();

	@Before
	public void setUp()
	{
		plugin.client = mock(Client.class);
		plugin.chatMessageManager = mock(ChatMessageManager.class);
		plugin.overlay = new BuildGuardOverlay();
		plugin.alarmOverlay = new AlarmOverlay(plugin.client);
		plugin.config = new BuildGuardConfig()
		{
			@Override
			public int prayer()
			{
				return 1;
			}
		};
		ItemComposition bones = mock(ItemComposition.class);
		when(bones.getName()).thenReturn("Dragon bones");
		when(plugin.client.getItemDefinition(536)).thenReturn(bones);
		when(plugin.client.getSkillExperience(Skill.PRAYER)).thenReturn(20);
	}

	private static MenuOptionClicked itemClick(String option)
	{
		MenuEntry entry = mock(MenuEntry.class);
		when(entry.getType()).thenReturn(MenuAction.CC_OP);
		when(entry.getOption()).thenReturn(option);
		when(entry.getTarget()).thenReturn("<col=ff9040>Dragon bones</col>");
		when(entry.isItemOp()).thenReturn(true);
		when(entry.getItemId()).thenReturn(536);
		return new MenuOptionClicked(entry);
	}

	@Test
	public void cancelsTheClickAndSaysWhy()
	{
		MenuOptionClicked event = itemClick("Bury");
		plugin.onMenuOptionClicked(event);
		assertTrue(event.isConsumed());
		verify(plugin.chatMessageManager).queue(any());
	}

	@Test
	public void leavesOtherClicksAlone()
	{
		MenuOptionClicked event = itemClick("Drop");
		plugin.onMenuOptionClicked(event);
		assertFalse(event.isConsumed());
		verify(plugin.chatMessageManager, never()).queue(any());
	}

	@Test
	public void cancelsTrainingASkillSetToNoXp()
	{
		plugin.config = new BuildGuardConfig()
		{
			@Override
			public boolean noXpWoodcutting()
			{
				return true;
			}
		};
		MenuEntry entry = mock(MenuEntry.class);
		when(entry.getType()).thenReturn(MenuAction.GAME_OBJECT_FIRST_OPTION);
		when(entry.getOption()).thenReturn("Chop down");
		when(entry.getTarget()).thenReturn("<col=ffff>Oak tree</col>");
		MenuOptionClicked event = new MenuOptionClicked(entry);
		plugin.onMenuOptionClicked(event);
		assertTrue(event.isConsumed());
		verify(plugin.chatMessageManager).queue(any());
	}
}
