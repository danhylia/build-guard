package com.buildguard;

import java.util.Locale;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.ParamID;
import net.runelite.api.Skill;
import net.runelite.api.StructComposition;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/**
 * Works out which skills the selected attack style trains, the same way the game's combat tab
 * script (and RuneLite's Attack Styles plugin) does.
 */
final class CombatStyle
{
	private static final int CASTING_STYLE = 4;
	private static final int PARTISAN = 30;

	private CombatStyle()
	{
	}

	/** Skills the current style gives XP in, Hitpoints included, or null if it can't be told. */
	static Skill[] skills(Client client)
	{
		int index = index(client);
		String name = styleName(client, client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY), index);
		return name == null ? null : forStyle(name, index);
	}

	/** Skills the style in this slot of the combat tab (0 to 3) would train with the current weapon. */
	static Skill[] skillsAt(Client client, int index)
	{
		String name = styleName(client, client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY), index);
		return name == null ? null : forStyle(name, index);
	}

	/** The selected style's name as the combat tab shows it, such as "Longrange", or null if it can't be told. */
	static String name(Client client)
	{
		int index = index(client);
		String name = styleName(client, client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY), index);
		if (name == null || name.isEmpty())
		{
			return null;
		}
		if (index == CASTING_STYLE + 1 && !name.toLowerCase(Locale.ROOT).contains("casting"))
		{
			name = "Defensive casting";
		}
		return Character.toUpperCase(name.charAt(0)) + name.substring(1).toLowerCase(Locale.ROOT);
	}

	/** The selected slot: 0 to 3 for the style buttons, 4 for autocast and 5 for defensive autocast. */
	static int index(Client client)
	{
		int index = client.getVarpValue(VarPlayerID.COM_MODE);
		if (index == CASTING_STYLE)
		{
			// staves keep defensive casting in a separate setting
			index += client.getVarbitValue(VarbitID.AUTOCAST_DEFMODE);
		}
		return index;
	}

	private static String styleName(Client client, int weaponType, int index)
	{
		EnumComposition weapons = client.getEnum(EnumID.WEAPON_STYLES);
		if (weapons == null)
		{
			return null;
		}
		int stylesEnum = weapons.getIntValue(weaponType);
		if (stylesEnum == -1)
		{
			// partisans have no styles enum
			String[] partisan = {"accurate", "aggressive", "aggressive", "defensive"};
			return weaponType == PARTISAN && index >= 0 && index < partisan.length ? partisan[index] : null;
		}
		EnumComposition styles = client.getEnum(stylesEnum);
		if (styles == null)
		{
			return null;
		}
		int[] structs = styles.getIntVals();
		if (index < 0 || index >= structs.length)
		{
			return null;
		}
		StructComposition struct = client.getStructComposition(structs[index]);
		return struct == null ? null : struct.getStringValue(ParamID.ATTACK_STYLE_NAME);
	}

	/** Skills a style trains, by its name in the game's data. Index 5 is defensive casting. */
	static Skill[] forStyle(String name, int index)
	{
		switch (name.toLowerCase(Locale.ROOT))
		{
			case "accurate":
				return new Skill[]{Skill.ATTACK, Skill.HITPOINTS};
			case "aggressive":
				return new Skill[]{Skill.STRENGTH, Skill.HITPOINTS};
			case "defensive":
				return index == CASTING_STYLE + 1
					? new Skill[]{Skill.MAGIC, Skill.DEFENCE, Skill.HITPOINTS}
					: new Skill[]{Skill.DEFENCE, Skill.HITPOINTS};
			case "controlled":
				return new Skill[]{Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS};
			case "ranging":
				return new Skill[]{Skill.RANGED, Skill.HITPOINTS};
			case "longrange":
				return new Skill[]{Skill.RANGED, Skill.DEFENCE, Skill.HITPOINTS};
			case "casting":
				return new Skill[]{Skill.MAGIC, Skill.HITPOINTS};
			case "defensive casting":
				return new Skill[]{Skill.MAGIC, Skill.DEFENCE, Skill.HITPOINTS};
			default:
				return null;
		}
	}
}
