package com.buildguard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.runelite.api.Quest;
import net.runelite.api.Skill;

/** One row of quest_xp.tsv: combat or Prayer XP that a quest hands out. */
final class QuestXp
{
	enum Type
	{
		/** Given automatically. */
		FIXED,
		/** Claimed separately after the quest, so it can be left. */
		AFTER,
		/** A lamp or tome: the player picks the skill. */
		CHOICE,
		/** Depends on something the plugin cannot see. */
		CHECK
	}

	/** Ordered from least to most serious. */
	enum Verdict
	{
		SAFE, CHOICE, CHECK, DONT_CLAIM, BREAKS
	}

	final Quest quest;
	final Type type;
	final Map<Skill, Double> xp;
	final String note;

	private QuestXp(Quest quest, Type type, Map<Skill, Double> xp, String note)
	{
		this.quest = quest;
		this.type = type;
		this.xp = Collections.unmodifiableMap(xp);
		this.note = note;
	}

	static List<QuestXp> load()
	{
		List<QuestXp> rows = new ArrayList<>();
		try (InputStream in = QuestXp.class.getResourceAsStream("quest_xp.tsv");
			BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
		{
			String line;
			while ((line = reader.readLine()) != null)
			{
				if (line.isEmpty() || line.startsWith("#"))
				{
					continue;
				}
				String[] cells = line.split("\t", -1);
				Map<Skill, Double> xp = new EnumMap<>(Skill.class);
				for (String pair : cells[2].split(","))
				{
					if (!pair.isEmpty())
					{
						String[] kv = pair.split("=");
						xp.put(Skill.valueOf(kv[0]), Double.parseDouble(kv[1]));
					}
				}
				rows.add(new QuestXp(Quest.valueOf(cells[0]), Type.valueOf(cells[1]), xp, cells[3]));
			}
		}
		catch (IOException e)
		{
			throw new UncheckedIOException(e);
		}
		return rows;
	}

	/** Skills this reward involves that matter for these limits. */
	List<Skill> affected(Limits limits, ToIntFunction<Skill> current)
	{
		List<Skill> skills = new ArrayList<>();
		for (Map.Entry<Skill, Double> reward : xp.entrySet())
		{
			Skill skill = reward.getKey();
			boolean matters = type == Type.CHECK
				? limits.isLimited(skill)
				: limits.wouldBreak(skill, current.applyAsInt(skill), reward.getValue());
			if (matters)
			{
				skills.add(skill);
			}
		}
		return skills;
	}

	Verdict verdict(Limits limits, ToIntFunction<Skill> current)
	{
		if (type == Type.CHOICE)
		{
			return Verdict.CHOICE;
		}
		if (affected(limits, current).isEmpty())
		{
			return Verdict.SAFE;
		}
		switch (type)
		{
			case AFTER:
				return Verdict.DONT_CLAIM;
			case CHECK:
				return Verdict.CHECK;
			default:
				return Verdict.BREAKS;
		}
	}

	static String normalise(String title)
	{
		return title == null ? "" : title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}
}
