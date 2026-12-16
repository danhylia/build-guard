package com.buildguard;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;

/**
 * Keeps a copy of the limits for each game account, so a pure and a main on the same RuneLite
 * profile don't share them. The settings panel always shows the logged-in account's limits: they
 * are loaded into it at login, and every change made while logged in is saved to that account.
 */
final class AccountLimits
{
	/** Settings that belong to an account rather than to the RuneLite profile. */
	static final List<String> KEYS = Arrays.asList(
		"attack", "strength", "defence", "hitpoints", "ranged", "magic", "prayer",
		"noXpAttack", "noXpStrength", "noXpDefence", "noXpHitpoints", "noXpRanged", "noXpPrayer", "noXpMagic",
		"noXpRunecraft", "noXpConstruction", "noXpAgility", "noXpHerblore", "noXpThieving", "noXpCrafting",
		"noXpFletching", "noXpSlayer", "noXpHunter", "noXpMining", "noXpSmithing", "noXpFishing", "noXpCooking",
		"noXpFiremaking", "noXpWoodcutting", "noXpFarming", "noXpSailing");
	static final String SAVED = "accountSaved";
	static final String PREFIX = "account.";

	enum Loaded
	{
		/** Not logged in, or nothing to do. */
		NONE,
		/** First time on this account: the current settings were saved for it. */
		ADOPTED,
		/** This account's own limits replaced the ones in the settings. */
		SWITCHED,
		/** The settings already held this account's limits. */
		SAME
	}

	private final ConfigManager configManager;
	private boolean loading;

	AccountLimits(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	/** Puts the logged-in account's limits into the settings, or saves the settings for it the first time. */
	Loaded load()
	{
		if (configManager.getRSProfileKey() == null)
		{
			return Loaded.NONE;
		}
		if (configManager.getRSProfileConfiguration(BuildGuardConfig.GROUP, SAVED) == null)
		{
			adopt();
			return Loaded.ADOPTED;
		}
		boolean changed = false;
		loading = true;
		try
		{
			for (String key : KEYS)
			{
				String saved = configManager.getRSProfileConfiguration(BuildGuardConfig.GROUP, PREFIX + key);
				if (Objects.equals(saved, configManager.getConfiguration(BuildGuardConfig.GROUP, key)))
				{
					continue;
				}
				changed = true;
				if (saved == null)
				{
					configManager.unsetConfiguration(BuildGuardConfig.GROUP, key);
				}
				else
				{
					configManager.setConfiguration(BuildGuardConfig.GROUP, key, saved);
				}
			}
		}
		finally
		{
			loading = false;
		}
		return changed ? Loaded.SWITCHED : Loaded.SAME;
	}

	/** Saves the settings as they are now for the logged-in account. */
	void adopt()
	{
		if (configManager.getRSProfileKey() == null)
		{
			return;
		}
		for (String key : KEYS)
		{
			store(key, configManager.getConfiguration(BuildGuardConfig.GROUP, key));
		}
		configManager.setRSProfileConfiguration(BuildGuardConfig.GROUP, SAVED, true);
	}

	/** Saves a change made in the settings to the logged-in account. */
	void changed(ConfigChanged event)
	{
		if (loading || event.getProfile() != null || !BuildGuardConfig.GROUP.equals(event.getGroup())
			|| !KEYS.contains(event.getKey()) || configManager.getRSProfileKey() == null)
		{
			return;
		}
		store(event.getKey(), event.getNewValue());
		configManager.setRSProfileConfiguration(BuildGuardConfig.GROUP, SAVED, true);
	}

	private void store(String key, String value)
	{
		if (value == null)
		{
			configManager.unsetRSProfileConfiguration(BuildGuardConfig.GROUP, PREFIX + key);
		}
		else
		{
			configManager.setRSProfileConfiguration(BuildGuardConfig.GROUP, PREFIX + key, value);
		}
	}
}
