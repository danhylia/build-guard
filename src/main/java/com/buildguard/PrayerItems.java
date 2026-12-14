package com.buildguard;

import java.util.Locale;
import java.util.Map;

/** Prayer XP for burying or scattering one item. */
final class PrayerItems
{
	/** Superior dragon bones. Anything not listed is assumed to be this big, so mistakes block too much, not too little. */
	static final double LARGEST = 150;

	// Values match RuneLite's skill calculator. Sunfire wine makes shards 6 rather than 5.
	private static final Map<String, Double> XP = Map.ofEntries(
		Map.entry("bones", 4.5),
		Map.entry("burnt bones", 4.5),
		Map.entry("wolf bones", 4.5),
		Map.entry("monkey bones", 5.0),
		Map.entry("bat bones", 5.3),
		Map.entry("blessed bone shards", 6.0),
		Map.entry("fiendish ashes", 10.0),
		Map.entry("big bones", 15.0),
		Map.entry("jogre bones", 15.0),
		Map.entry("wyrmling bones", 21.0),
		Map.entry("zogre bones", 22.5),
		Map.entry("shaikahan bones", 25.0),
		Map.entry("vile ashes", 25.0),
		Map.entry("babydragon bones", 30.0),
		Map.entry("wyrm bones", 50.0),
		Map.entry("strykewyrm bones", 60.0),
		Map.entry("malicious ashes", 65.0),
		Map.entry("dragon bones", 72.0),
		Map.entry("wyvern bones", 72.0),
		Map.entry("drake bones", 80.0),
		Map.entry("fayrg bones", 84.0),
		Map.entry("abyssal ashes", 85.0),
		Map.entry("lava dragon bones", 85.0),
		Map.entry("raurg bones", 96.0),
		Map.entry("frost dragon bones", 100.0),
		Map.entry("hydra bones", 110.0),
		Map.entry("infernal ashes", 110.0),
		Map.entry("dagannoth bones", 125.0),
		Map.entry("ourg bones", 140.0),
		Map.entry("superior dragon bones", LARGEST));

	private PrayerItems()
	{
	}

	static double xp(String name)
	{
		return name == null ? LARGEST : XP.getOrDefault(name.toLowerCase(Locale.ROOT), LARGEST);
	}

	/** True for things that turn into Prayer XP when used on an altar or similar. */
	static boolean isOfferable(String name)
	{
		if (name == null)
		{
			return false;
		}
		String n = name.toLowerCase(Locale.ROOT);
		// plain "Ashes" come from fires and give no Prayer XP
		return n.endsWith("bones") || n.endsWith(" ashes") || n.contains("bonemeal") || n.contains("bone shards");
	}
}
