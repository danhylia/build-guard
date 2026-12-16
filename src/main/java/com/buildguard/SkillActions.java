package com.buildguard;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.runelite.api.MenuAction;
import net.runelite.api.Skill;

/**
 * Recognises clicks that start training a skill, from the menu option and target text alone.
 *
 * <p>The rules lean towards catching too much: a click that might train a blocked skill is
 * treated as if it does. Fighting is handled in {@link ActionGuard}, because the attack style
 * rather than the click decides which combat skill gets the XP.
 */
final class SkillActions
{
	/** Any XP at all, for skills that can only be blocked outright and have no level limit. */
	static final double ANY_XP = 1;
	/** The most one cast is assumed to give, for Magic level limits. */
	static final double CAST_XP = 500;

	private static final Set<String> THIEVING_OPTIONS = set(
		"pickpocket", "steal-from", "steal from", "pick-lock", "picklock", "crack", "search for traps");

	private static final Set<String> SAILING_OPTIONS = set(
		"trim", "trim-sail", "trim-sails", "deploy", "navigate", "set-sail", "set-sails");

	private static final Set<String> FARMING_OPTIONS = set(
		"rake", "harvest", "check-health", "cure", "prune");

	static final class Training
	{
		final Skill skill;
		final double xp;
		final String what;

		Training(Skill skill, double xp, String what)
		{
			this.skill = skill;
			this.xp = xp;
			this.what = what;
		}
	}

	private SkillActions()
	{
	}

	/** The skill this click would train, or null. Option and target must already be lower case. */
	static Training find(MenuAction action, String option, String target, boolean itemOp, int objectId)
	{
		if (action == null)
		{
			return null;
		}
		String type = action.name();
		boolean object = type.startsWith("GAME_OBJECT_");
		boolean npc = type.startsWith("NPC_");
		boolean onObject = action == MenuAction.WIDGET_TARGET_ON_GAME_OBJECT;
		boolean onItem = action == MenuAction.WIDGET_TARGET_ON_WIDGET;

		if (option.equals("cast"))
		{
			return new Training(Skill.MAGIC, CAST_XP, "casting that spell");
		}
		if (THIEVING_OPTIONS.contains(option))
		{
			return train(Skill.THIEVING, "stealing");
		}
		if (npc && option.equals("assignment"))
		{
			return train(Skill.SLAYER, "getting a Slayer task");
		}
		if (SAILING_OPTIONS.contains(option) || (object && option.startsWith("board") && target.contains("gangplank")))
		{
			return train(Skill.SAILING, "that sailing action");
		}
		if (object && option.startsWith("chop"))
		{
			return train(Skill.WOODCUTTING, "chopping that");
		}
		if (object && option.equals("mine"))
		{
			return train(Skill.MINING, "mining that");
		}
		if (npc && target.contains("fishing spot"))
		{
			return train(Skill.FISHING, "fishing there");
		}
		if (firemaking(object, itemOp, onItem, option, target))
		{
			return train(Skill.FIREMAKING, "lighting that");
		}
		if ((object && option.equals("cook"))
			|| (onObject && (target.contains("raw ") || target.contains("uncooked") || target.contains("dough")))
			|| (onItem && target.contains("grapes")))
		{
			return train(Skill.COOKING, "cooking that");
		}
		if (onObject && target.contains("furnace"))
		{
			// bars, sand and soda ash at a furnace make jewellery or glass; ore is smelted
			boolean crafting = target.contains("gold bar") || target.contains("silver bar")
				|| target.contains("sand") || target.contains("soda ash");
			return crafting ? train(Skill.CRAFTING, "crafting that") : train(Skill.SMITHING, "smelting that");
		}
		if ((object && (option.equals("smelt") || option.equals("smith"))) || (onObject && target.contains("anvil")))
		{
			return train(Skill.SMITHING, "smithing that");
		}
		if (crafting(object, onObject, onItem, option, target))
		{
			return train(Skill.CRAFTING, "crafting that");
		}
		if (onItem && fletching(target))
		{
			return train(Skill.FLETCHING, "fletching that");
		}
		if ((itemOp && option.equals("clean") && target.contains("grimy"))
			|| (onItem && (target.contains("vial of water") || target.contains("(unf)"))))
		{
			return train(Skill.HERBLORE, "making that");
		}
		if ((object && option.equals("craft-rune"))
			|| (onObject && target.contains("altar")
				&& (target.contains("essence") || target.contains("talisman") || target.contains("tiara"))))
		{
			return train(Skill.RUNECRAFT, "crafting runes");
		}
		if ((itemOp && option.equals("lay"))
			|| (npc && option.equals("catch"))
			|| (object && (option.equals("check") || option.equals("reset")) && isTrap(target)))
		{
			return train(Skill.HUNTER, "hunting");
		}
		if (object && (option.equals("build") || (option.equals("fix") && target.contains("brazier"))))
		{
			return train(Skill.CONSTRUCTION, "building that");
		}
		if ((object && (FARMING_OPTIONS.contains(option) || picking(option, target)))
			|| (onObject && (target.contains("seed ->") || target.contains("sapling ->")
				|| target.contains("compost ->"))))
		{
			return train(Skill.FARMING, "farming that");
		}
		if (object && AgilityObstacles.isCourse(objectId))
		{
			return train(Skill.AGILITY, "that agility obstacle");
		}
		return null;
	}

	private static boolean firemaking(boolean object, boolean itemOp, boolean onItem, String option, String target)
	{
		return (itemOp && option.equals("light") && target.contains("log"))
			|| (onItem && target.contains("tinderbox") && target.contains("log"))
			|| (object && target.contains("brazier") && (option.equals("feed") || option.equals("light")))
			|| (object && target.contains("campfire") && (option.equals("tend-to") || option.equals("add-logs")));
	}

	private static boolean crafting(boolean object, boolean onObject, boolean onItem, String option, String target)
	{
		if (object && (option.equals("spin") || option.equals("weave")))
		{
			return true;
		}
		if (onObject && (target.contains("spinning wheel") || target.contains("potter's wheel")
			|| target.contains("pottery oven") || target.contains("loom")))
		{
			return true;
		}
		return onItem && (target.contains("chisel") || target.contains("needle")
			|| target.contains("glassblowing pipe") || (target.contains("battlestaff") && target.contains("orb")));
	}

	private static boolean fletching(String target)
	{
		return (target.contains("knife") && target.contains("log"))
			|| target.contains("bow string") || target.contains("feather") || target.contains("arrowtips")
			|| target.contains("dart tip") || target.contains("bolt tips") || target.contains("javelin");
	}

	/** Picking from a grown farming patch, but not flax, wheat or cabbages in a field. */
	private static boolean picking(String option, String target)
	{
		return (option.equals("pick") && target.contains("herb"))
			|| (option.startsWith("pick-") && (target.contains("bush") || target.contains("tree")
				|| target.contains("cactus") || target.contains("patch")));
	}

	private static boolean isTrap(String target)
	{
		return target.contains("trap") || target.contains("snare") || target.contains("shaking box")
			|| target.contains("deadfall") || target.contains("pitfall");
	}

	/**
	 * The skill a product in a "how many?" window trains, from the window's title and the product's
	 * name, or null if neither says. Both must be lower case.
	 */
	static Skill product(String title, String name)
	{
		if (title.contains("cook") || title.contains("bake"))
		{
			return Skill.COOKING;
		}
		if (title.contains("smelt"))
		{
			return Skill.SMITHING;
		}
		if (title.contains("fletch") || title.contains("string"))
		{
			return Skill.FLETCHING;
		}
		if (title.contains("spin") || title.contains("weave") || title.contains("blow") || title.contains("cut"))
		{
			return Skill.CRAFTING;
		}
		if (containsAny(name, "ring", "necklace", "amulet", "bracelet", "vial", "orb", "glass", "lantern",
			"bowl", "pie dish", "pot", "pots", "unfired", "vambraces", "chaps", "body", "coif", "cowl", "boots", "gloves",
			"battlestaff", "bow string", "ball of wool", "cloth", "sapphire", "emerald", "ruby",
			"diamond", "dragonstone", "onyx", "zenyte", "opal", "jade", "topaz"))
		{
			return Skill.CRAFTING;
		}
		if (name.contains("potion") || name.startsWith("anti") || containsAny(name, "(unf)", "(1)", "(2)",
			"(3)", "(4)", "brew", "mix", "tar", "serum", "restore"))
		{
			return Skill.HERBLORE;
		}
		if (containsAny(name, "(u)", "shortbow", "longbow", "crossbow", "arrow", "arrows", "arrowtips", "bolt",
			"bolts", "dart", "darts", "javelin", "javelins", "shaft", "shafts", "stock", "limbs"))
		{
			return Skill.FLETCHING;
		}
		if (name.endsWith(" bar") || name.contains("cannonball"))
		{
			return Skill.SMITHING;
		}
		if (containsAny(name, "wine", "pie", "pizza", "cake", "stew", "bread", "curry", "cooked", "roast",
			"baked", "shrimps", "anchovies", "sardine", "herring", "trout", "pike", "salmon", "tuna",
			"lobster", "bass", "swordfish", "monkfish", "shark", "karambwan", "manta ray", "anglerfish",
			"dark crab", "sea turtle", "chicken", "meat", "beef", "pies", "pizzas", "cakes"))
		{
			return Skill.COOKING;
		}
		return null;
	}

	/** True if the text has any of these as whole words, or contains any that start with a bracket. */
	private static boolean containsAny(String text, String... parts)
	{
		String padded = " " + text.replaceAll("[^a-z0-9()' ]", " ") + " ";
		for (String part : parts)
		{
			if (part.startsWith("(") ? text.contains(part) : padded.contains(" " + part + " "))
			{
				return true;
			}
		}
		return false;
	}

	private static Training train(Skill skill, String what)
	{
		return new Training(skill, ANY_XP, what);
	}

	private static Set<String> set(String... options)
	{
		return new HashSet<>(Arrays.asList(options));
	}
}
