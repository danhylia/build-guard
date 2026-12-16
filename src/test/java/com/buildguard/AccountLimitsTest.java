package com.buildguard;

import java.util.HashMap;
import java.util.Map;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Limits saved per game account, with RuneLite's config store faked. */
public class AccountLimitsTest
{
	private static final String GROUP = BuildGuardConfig.GROUP;

	private final ConfigManager configManager = mock(ConfigManager.class);
	/** The RuneLite profile's settings, which the settings panel shows. */
	private final Map<String, String> settings = new HashMap<>();
	/** Per-account settings, by account then key. */
	private final Map<String, Map<String, String>> accounts = new HashMap<>();
	private String account;
	private AccountLimits accountLimits;

	@Before
	public void setUp()
	{
		when(configManager.getRSProfileKey()).thenAnswer(call -> account);
		when(configManager.getConfiguration(any(), anyString())).thenAnswer(call -> settings.get(call.<String>getArgument(1)));
		doAnswer(call ->
		{
			String key = call.getArgument(1);
			String old = settings.put(key, String.valueOf((Object) call.getArgument(2)));
			changed(key, old, settings.get(key));
			return null;
		}).when(configManager).setConfiguration(any(), anyString(), anyString());
		doAnswer(call ->
		{
			String key = call.getArgument(1);
			changed(key, settings.remove(key), null);
			return null;
		}).when(configManager).unsetConfiguration(any(), anyString());
		when(configManager.getRSProfileConfiguration(any(), anyString()))
			.thenAnswer(call -> saved().get(call.<String>getArgument(1)));
		doAnswer(call -> saved().put(call.getArgument(1), String.valueOf((Object) call.getArgument(2))))
			.when(configManager).setRSProfileConfiguration(any(), anyString(), any(Object.class));
		doAnswer(call -> saved().remove(call.<String>getArgument(1)))
			.when(configManager).unsetRSProfileConfiguration(any(), anyString());
		accountLimits = new AccountLimits(configManager);
	}

	private Map<String, String> saved()
	{
		return accounts.computeIfAbsent(account, a -> new HashMap<>());
	}

	/** What the plugin does with a change made in the settings panel. */
	private void changed(String key, String old, String now)
	{
		ConfigChanged event = new ConfigChanged();
		event.setGroup(GROUP);
		event.setKey(key);
		event.setOldValue(old);
		event.setNewValue(now);
		accountLimits.changed(event);
	}

	private void edit(String key, String value)
	{
		String old = settings.put(key, value);
		changed(key, old, value);
	}

	@Test
	public void doesNothingWhenLoggedOut()
	{
		assertEquals(AccountLimits.Loaded.NONE, accountLimits.load());
	}

	@Test
	public void firstAccountKeepsTheCurrentSettings()
	{
		settings.put("defence", "1");
		account = "pure";
		assertEquals(AccountLimits.Loaded.ADOPTED, accountLimits.load());
		assertEquals("1", settings.get("defence"));
		assertEquals("1", accounts.get("pure").get("account.defence"));
	}

	@Test
	public void eachAccountGetsItsOwnLimits()
	{
		settings.put("defence", "1");
		account = "pure";
		accountLimits.load();

		account = "main";
		accountLimits.load();
		edit("defence", "99");
		edit("noXpSailing", "true");

		account = "pure";
		assertEquals(AccountLimits.Loaded.SWITCHED, accountLimits.load());
		assertEquals("1", settings.get("defence"));
		assertEquals(null, settings.get("noXpSailing"));

		account = "main";
		assertEquals(AccountLimits.Loaded.SWITCHED, accountLimits.load());
		assertEquals("99", settings.get("defence"));
		assertEquals("true", settings.get("noXpSailing"));
		assertEquals(AccountLimits.Loaded.SAME, accountLimits.load());
	}

	@Test
	public void changesWhileLoggedOutAreNotSavedToAnAccount()
	{
		account = "pure";
		accountLimits.load();
		account = null;
		edit("attack", "60");
		assertEquals(null, accounts.get("pure").get("account.attack"));
	}

	@Test
	public void otherSettingsAreNotPerAccount()
	{
		account = "pure";
		accountLimits.load();
		edit("blockBones", "false");
		assertEquals(null, accounts.get("pure").get("account.blockBones"));
	}
}
