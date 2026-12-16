package com.buildguard;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetUtil;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "Build Guard",
	description = "Set level limits or block all XP per skill: warns about quest XP and cancels clicks that would pass a limit",
	tags = {"pure", "xp", "defence", "zerker", "prayer", "quest", "lamp", "guard", "skiller", "block"}
)
public class BuildGuardPlugin extends Plugin
{
	/** Ticks to wait after login before stats and quest states can be trusted. */
	private static final int SETTLE_TICKS = 3;
	private static final int QUEST_CHECK_TICKS = 10;
	private static final int PASSIVE_WARNING_XP = 1000;
	private static final int PANEL_REFRESH_TICKS = 100;
	/** Being attacked raises a standing auto-retaliate alarm again, but not more often than this. */
	private static final long REPEAT_ALARM_MS = 5000;
	private static final int AUTO_RETALIATE_ON = 0;
	private static final Color FIX_THIS = Color.RED;
	private static final Color SAFE = new Color(0, 220, 0);
	private static final Color OPEN_TAB = Color.YELLOW;
	/** The combat tab's button in each window layout: fixed, resizable classic, resizable modern, mobile. */
	private static final int[] COMBAT_TAB_BUTTONS = {
		InterfaceID.Toplevel.STONE0, InterfaceID.ToplevelOsrsStretch.STONE0,
		InterfaceID.ToplevelPreEoc.STONE0, InterfaceID.ToplevelOsm.STONE0
	};
	/** The four style buttons in the combat tab. */
	private static final int[] STYLE_BUTTONS = {
		InterfaceID.CombatInterface._0, InterfaceID.CombatInterface._1,
		InterfaceID.CombatInterface._2, InterfaceID.CombatInterface._3
	};

	@Inject
	Client client;
	@Inject
	BuildGuardConfig config;
	@Inject
	ChatMessageManager chatMessageManager;
	@Inject
	ClientToolbar clientToolbar;
	@Inject
	OverlayManager overlayManager;
	@Inject
	BuildGuardOverlay overlay;
	@Inject
	AlarmOverlay alarmOverlay;
	@Inject
	ConfigManager configManager;

	List<QuestXp> quests;
	BuildGuardPanel panel;
	private NavigationButton button;
	AccountLimits accountLimits;

	private final Set<Quest> warnedStarted = EnumSet.noneOf(Quest.class);
	private final Set<Skill> warnedNear = EnumSet.noneOf(Skill.class);
	private final Set<Skill> warnedOver = EnumSet.noneOf(Skill.class);
	private final Map<Skill, Integer> lastXp = new EnumMap<>(Skill.class);
	private String openJournal = "";
	private Skill recentSkill;
	private int ticks;
	private boolean greet = true;
	private boolean panelStale = true;
	private boolean warnedPassive;
	private String alarmText;
	private boolean alarmRetaliate;
	private long alarmRaisedAt;

	@Provides
	BuildGuardConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(BuildGuardConfig.class);
	}

	@Override
	protected void startUp()
	{
		quests = QuestXp.load();
		resetSession();
		panel = new BuildGuardPanel();
		button = NavigationButton.builder()
			.tooltip("Build Guard")
			.icon(icon())
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(button);
		overlayManager.add(overlay);
		overlayManager.add(alarmOverlay);
		accountLimits = new AccountLimits(configManager);
		if (config.perAccount())
		{
			accountLimits.load();
		}
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(button);
		overlay.clear();
		overlayManager.remove(overlay);
		alarmOverlay.clear();
		overlayManager.remove(alarmOverlay);
	}

	private void resetSession()
	{
		warnedStarted.clear();
		warnedNear.clear();
		warnedOver.clear();
		lastXp.clear();
		openJournal = "";
		recentSkill = null;
		ticks = 0;
		greet = true;
		panelStale = true;
		warnedPassive = false;
		clearAlarm();
	}

	Limits limits()
	{
		Map<Skill, Integer> caps = new EnumMap<>(Skill.class);
		caps.put(Skill.ATTACK, config.attack());
		caps.put(Skill.STRENGTH, config.strength());
		caps.put(Skill.DEFENCE, config.defence());
		caps.put(Skill.HITPOINTS, config.hitpoints());
		caps.put(Skill.RANGED, config.ranged());
		caps.put(Skill.MAGIC, config.magic());
		caps.put(Skill.PRAYER, config.prayer());
		Set<Skill> blocked = EnumSet.noneOf(Skill.class);
		for (Skill skill : Skill.values())
		{
			if (noXp(skill))
			{
				blocked.add(skill);
			}
		}
		return new Limits(caps, blocked);
	}

	private boolean noXp(Skill skill)
	{
		switch (skill)
		{
			case ATTACK:
				return config.noXpAttack();
			case STRENGTH:
				return config.noXpStrength();
			case DEFENCE:
				return config.noXpDefence();
			case RANGED:
				return config.noXpRanged();
			case PRAYER:
				return config.noXpPrayer();
			case MAGIC:
				return config.noXpMagic();
			case RUNECRAFT:
				return config.noXpRunecraft();
			case CONSTRUCTION:
				return config.noXpConstruction();
			case HITPOINTS:
				return config.noXpHitpoints();
			case AGILITY:
				return config.noXpAgility();
			case HERBLORE:
				return config.noXpHerblore();
			case THIEVING:
				return config.noXpThieving();
			case CRAFTING:
				return config.noXpCrafting();
			case FLETCHING:
				return config.noXpFletching();
			case SLAYER:
				return config.noXpSlayer();
			case HUNTER:
				return config.noXpHunter();
			case MINING:
				return config.noXpMining();
			case SMITHING:
				return config.noXpSmithing();
			case FISHING:
				return config.noXpFishing();
			case COOKING:
				return config.noXpCooking();
			case FIREMAKING:
				return config.noXpFiremaking();
			case WOODCUTTING:
				return config.noXpWoodcutting();
			case FARMING:
				return config.noXpFarming();
			case SAILING:
				return config.noXpSailing();
			default:
				return false;
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (event.isConsumed())
		{
			return;
		}
		ActionGuard.Switches on = new ActionGuard.Switches();
		on.bones = config.blockBones();
		on.offerings = config.blockOfferings();
		on.lamps = config.blockLamps();
		on.cannon = config.blockCannon();
		on.dummy = config.blockDummy();
		on.skilling = config.blockSkilling();
		on.combat = config.blockCombat();
		on.biggestLampXp = config.biggestLamp();

		ActionGuard.Click click = describe(event);
		ActionGuard.Block block = ActionGuard.check(click, limits(), client::getSkillExperience, on);
		if (block != null)
		{
			event.consume();
			warn(block.reason);
			return;
		}
		SkillActions.Training training = SkillActions.find(click.action, click.option.toLowerCase(Locale.ROOT),
			click.target.toLowerCase(Locale.ROOT), click.itemOp, click.objectId);
		if (training != null)
		{
			recentSkill = training.skill;
		}
	}

	private ActionGuard.Click describe(MenuOptionClicked event)
	{
		ActionGuard.Click click = new ActionGuard.Click();
		click.action = event.getMenuAction();
		click.option = event.getMenuOption() == null ? "" : Text.removeTags(event.getMenuOption());
		click.target = event.getMenuTarget() == null ? "" : Text.removeTags(event.getMenuTarget());
		click.itemOp = event.isItemOp();
		if (click.itemOp)
		{
			click.itemName = client.getItemDefinition(event.getItemId()).getName();
		}
		click.lampSkill = lampSkill(event, click.option);
		click.wilderness = client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1;
		if (click.action != null && click.action.name().startsWith("GAME_OBJECT_"))
		{
			click.objectId = event.getId();
		}
		click.combatSkills = CombatStyle.skills(client);
		click.slayerTask = client.getVarpValue(VarPlayerID.SLAYER_COUNT) > 0;
		describeMakeWindow(event, click);

		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		if (click.action == MenuAction.WIDGET_TARGET_ON_GAME_OBJECT)
		{
			Widget used = client.getSelectedWidget();
			if (used != null && used.getItemId() > 0)
			{
				click.usedItemName = client.getItemDefinition(used.getItemId()).getName();
				click.usedItemCount = inventory == null ? 1 : inventory.count(used.getItemId());
			}
		}
		if (inventory != null && click.action != null && click.action.name().startsWith("GAME_OBJECT_"))
		{
			click.carriedPrayerXp = carriedPrayerXp(inventory);
		}
		return click;
	}

	/** Fills in the product and title if this click is on a product in a "how many?" window. */
	private void describeMakeWindow(MenuOptionClicked event, ActionGuard.Click click)
	{
		MenuEntry entry = event.getMenuEntry();
		Widget clicked = entry == null ? null : entry.getWidget();
		if (clicked == null || WidgetUtil.componentToInterface(clicked.getId()) != InterfaceID.SKILLMULTI
			|| clicked.getId() < InterfaceID.Skillmulti.A || clicked.getId() > InterfaceID.Skillmulti.R)
		{
			return;
		}
		click.makeProduct = click.target.toLowerCase(Locale.ROOT);
		Widget title = client.getWidget(InterfaceID.Skillmulti.TITLE);
		click.makeTitle = title == null || title.getText() == null ? ""
			: Text.removeTags(title.getText()).toLowerCase(Locale.ROOT);
		click.recentSkill = recentSkill;
	}

	private double carriedPrayerXp(ItemContainer inventory)
	{
		double total = 0;
		for (Item item : inventory.getItems())
		{
			if (item.getId() > 0)
			{
				String name = client.getItemDefinition(item.getId()).getName();
				if (PrayerItems.isOfferable(name))
				{
					total += PrayerItems.xp(name) * item.getQuantity();
				}
			}
		}
		return total;
	}

	/** The skill being picked, if this click is in the XP lamp window. */
	private Skill lampSkill(MenuOptionClicked event, String option)
	{
		Widget window = client.getWidget(InterfaceID.Xpreward.UNIVERSE);
		if (window == null || window.isHidden())
		{
			return null;
		}
		MenuEntry entry = event.getMenuEntry();
		Widget clicked = entry == null ? null : entry.getWidget();
		for (Skill skill : Skill.values())
		{
			if (skill.getName().equalsIgnoreCase(option)
				|| (clicked != null && clicked.getId() == lampComponent(skill)))
			{
				return skill;
			}
		}
		return null;
	}

	private static int lampComponent(Skill skill)
	{
		switch (skill)
		{
			case ATTACK:
				return InterfaceID.Xpreward.ATTACK;
			case STRENGTH:
				return InterfaceID.Xpreward.STRENGTH;
			case DEFENCE:
				return InterfaceID.Xpreward.DEFENCE;
			case HITPOINTS:
				return InterfaceID.Xpreward.HITPOINTS;
			case RANGED:
				return InterfaceID.Xpreward.RANGED;
			case MAGIC:
				return InterfaceID.Xpreward.MAGIC;
			case PRAYER:
				return InterfaceID.Xpreward.PRAYER;
			case RUNECRAFT:
				return InterfaceID.Xpreward.RUNECRAFT;
			case CONSTRUCTION:
				return InterfaceID.Xpreward.CONSTRUCTION;
			case AGILITY:
				return InterfaceID.Xpreward.AGILITY;
			case HERBLORE:
				return InterfaceID.Xpreward.HERBLORE;
			case THIEVING:
				return InterfaceID.Xpreward.THIEVING;
			case CRAFTING:
				return InterfaceID.Xpreward.CRAFTING;
			case FLETCHING:
				return InterfaceID.Xpreward.FLETCHING;
			case SLAYER:
				return InterfaceID.Xpreward.SLAYER;
			case HUNTER:
				return InterfaceID.Xpreward.HUNTER;
			case MINING:
				return InterfaceID.Xpreward.MINING;
			case SMITHING:
				return InterfaceID.Xpreward.SMITHING;
			case FISHING:
				return InterfaceID.Xpreward.FISHING;
			case COOKING:
				return InterfaceID.Xpreward.COOKING;
			case FIREMAKING:
				return InterfaceID.Xpreward.FIREMAKING;
			case WOODCUTTING:
				return InterfaceID.Xpreward.WOODCUTTING;
			case FARMING:
				return InterfaceID.Xpreward.FARMING;
			case SAILING:
				return InterfaceID.Xpreward.SAILING;
			default:
				return -1;
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			resetSession();
			panel.show("Log in to see your quests.");
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (BuildGuardConfig.GROUP.equals(event.getGroup()))
		{
			if (accountLimits != null && config.perAccount())
			{
				if ("perAccount".equals(event.getKey()) && event.getProfile() == null)
				{
					// switched on: start from what the settings show now
					accountLimits.adopt();
				}
				accountLimits.changed(event);
			}
			if (event.getProfile() != null)
			{
				return;
			}
			alarmText = null;
			warnedStarted.clear();
			warnedNear.clear();
			warnedOver.clear();
			openJournal = "";
			warnedPassive = false;
			panelStale = true;
		}
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		if (event.getNewProfile() == null || accountLimits == null || !config.perAccount())
		{
			return;
		}
		switch (accountLimits.load())
		{
			case ADOPTED:
				chat("Build Guard: this account had no limits of its own yet, so it keeps the ones in your settings."
					+ " Changes you make while logged in are saved for this account only.");
				break;
			case SWITCHED:
				chat("Build Guard: loaded this account's own limits. Reopen the plugin settings to see them.");
				break;
			default:
				break;
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		Skill skill = event.getSkill();
		int xp = event.getXp();
		Integer before = lastXp.put(skill, xp);
		if (before == null || xp == before)
		{
			return;
		}
		Limits limits = limits();
		if (!limits.isLimited(skill))
		{
			return;
		}
		panelStale = true;
		if (limits.isBlocked(skill))
		{
			if (xp > before && warnedOver.add(skill))
			{
				warn("You gained " + skill.getName() + " XP, which you set to block. Build Guard can't cancel"
					+ " whatever gave it, so stop doing that.");
			}
			return;
		}
		double left = limits.headroom(skill, xp);
		if (left < 0 && warnedOver.add(skill))
		{
			warn(skill.getName() + " is now past your limit of " + limits.cap(skill) + ".");
		}
		else if (left >= 0 && left < config.nearLimitXp() && warnedNear.add(skill))
		{
			warn((int) left + " " + skill.getName() + " XP left before you pass " + limits.cap(skill) + ".");
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (++ticks < SETTLE_TICKS)
		{
			return;
		}
		if (ticks % PANEL_REFRESH_TICKS == 0)
		{
			panelStale = true;
		}
		Limits limits = limits();
		if (greet)
		{
			greet = false;
			for (Skill skill : Skill.values())
			{
				lastXp.putIfAbsent(skill, client.getSkillExperience(skill));
			}
			String set = limits.describe();
			chat(set.isEmpty()
				? "Build Guard: no limits set, so nothing is being guarded."
				: "Build Guard is watching: " + set + ".");
		}
		if (config.questWarnings())
		{
			checkJournal(limits);
			if (ticks % QUEST_CHECK_TICKS == 0)
			{
				checkStartedQuests(limits);
			}
		}
		if (ticks % QUEST_CHECK_TICKS == 0)
		{
			checkPassivePrayer(limits);
		}
		checkAlarm(limits);
		if (panelStale && (ticks == SETTLE_TICKS || ticks % QUEST_CHECK_TICKS == 0))
		{
			panelStale = false;
			panel.show(panelText(limits));
		}
	}

	/** Raises the alarm when the combat situation changes into one that could train a full skill. */
	void checkAlarm(Limits limits)
	{
		Alarm.State state = new Alarm.State();
		state.styleSkills = CombatStyle.skills(client);
		state.styleName = CombatStyle.name(client);
		state.autoRetaliate = client.getVarpValue(VarPlayerID.OPTION_NODEF) == AUTO_RETALIATE_ON;
		Alarm.Settings settings = new Alarm.Settings();
		settings.retaliate = config.retaliateAlarm();
		settings.style = config.styleAlarm();
		settings.marginXp = config.alarmMarginXp();

		Alarm.Result result = Alarm.check(state, limits, client::getSkillExperience, settings);
		if (result == null)
		{
			clearAlarm();
			return;
		}
		alarmRetaliate = result.retaliate;
		if (!result.text.equals(alarmText))
		{
			alarmText = result.text;
			raiseAlarm();
		}
		alarmOverlay.highlight(highlights(result, limits, settings));
	}

	/** The buttons to outline: the combat tab if it is closed, otherwise what to change inside it. */
	Map<Integer, Color> highlights(Alarm.Result result, Limits limits, Alarm.Settings settings)
	{
		Map<Integer, Color> found = new LinkedHashMap<>();
		Widget tab = client.getWidget(InterfaceID.CombatInterface.UNIVERSE);
		if (tab == null || tab.isHidden())
		{
			for (int button : COMBAT_TAB_BUTTONS)
			{
				found.put(button, OPEN_TAB);
			}
			return found;
		}
		if (result.retaliate)
		{
			found.put(InterfaceID.CombatInterface.RETALIATE, FIX_THIS);
		}
		if (result.style)
		{
			int selected = CombatStyle.index(client);
			if (selected < STYLE_BUTTONS.length)
			{
				found.put(STYLE_BUTTONS[selected], FIX_THIS);
			}
			else
			{
				found.put(selected == STYLE_BUTTONS.length ? InterfaceID.CombatInterface.AUTOCAST_NORMAL
					: InterfaceID.CombatInterface.AUTOCAST_DEFENSIVE, FIX_THIS);
			}
			for (int i = 0; i < STYLE_BUTTONS.length; i++)
			{
				if (i != selected && Alarm.safe(CombatStyle.skillsAt(client, i), limits, client::getSkillExperience,
					settings))
				{
					found.put(STYLE_BUTTONS[i], SAFE);
				}
			}
		}
		return found;
	}

	private void clearAlarm()
	{
		if (alarmText != null && alarmOverlay != null)
		{
			alarmOverlay.clear();
		}
		alarmText = null;
		alarmRetaliate = false;
	}

	private void raiseAlarm()
	{
		alarmRaisedAt = System.currentTimeMillis();
		alarmOverlay.show(alarmText, config.alarmSeconds(), config.flashScreen());
		chat(alarmText);
	}

	/** Something starting to attack you is when auto-retaliate would train the full skill, so say it again. */
	@Subscribe
	public void onInteractingChanged(InteractingChanged event)
	{
		if (alarmText != null && alarmRetaliate && event.getSource() instanceof NPC
			&& event.getTarget() != null && event.getTarget() == client.getLocalPlayer()
			&& !alarmOverlay.showing() && System.currentTimeMillis() - alarmRaisedAt > REPEAT_ALARM_MS)
		{
			raiseAlarm();
		}
	}

	/** A bonecrusher or ash sanctifier gives Prayer XP with no click to cancel, so it can only be warned about. */
	private void checkPassivePrayer(Limits limits)
	{
		if (warnedPassive || !limits.isLimited(Skill.PRAYER)
			|| limits.headroom(Skill.PRAYER, client.getSkillExperience(Skill.PRAYER))
				>= Math.max(PASSIVE_WARNING_XP, config.nearLimitXp()))
		{
			return;
		}
		for (int container : new int[]{InventoryID.INV, InventoryID.WORN})
		{
			ItemContainer items = client.getItemContainer(container);
			if (items == null)
			{
				continue;
			}
			for (Item item : items.getItems())
			{
				if (item.getId() > 0)
				{
					String name = client.getItemDefinition(item.getId()).getName();
					String lower = name.toLowerCase(Locale.ROOT);
					if (lower.contains("bonecrusher") || lower.contains("ash sanctifier"))
					{
						warnedPassive = true;
						warn(name + " gives Prayer XP by itself and you are close to your limit. It can't be blocked.");
						return;
					}
				}
			}
		}
	}

	private void checkJournal(Limits limits)
	{
		String title = journalTitle();
		if (title.equals(openJournal))
		{
			return;
		}
		openJournal = title;
		if (title.isEmpty())
		{
			return;
		}
		for (Quest quest : questsListed())
		{
			if (QuestXp.normalise(quest.getName()).equals(title))
			{
				String warning = questWarning(quest, limits);
				if (warning != null && quest.getState(client) != QuestState.FINISHED)
				{
					warn(warning);
				}
				return;
			}
		}
	}

	private String journalTitle()
	{
		for (int component : new int[]{InterfaceID.Questjournal.TITLE,
			InterfaceID.QuestjournalOverview.TITLE, InterfaceID.Questdisplay.TITLE})
		{
			Widget widget = client.getWidget(component);
			if (widget != null && !widget.isHidden() && widget.getText() != null)
			{
				String title = QuestXp.normalise(Text.removeTags(widget.getText()));
				if (!title.isEmpty())
				{
					return title;
				}
			}
		}
		return "";
	}

	private Set<Quest> questsListed()
	{
		Set<Quest> listed = EnumSet.noneOf(Quest.class);
		for (QuestXp row : quests)
		{
			listed.add(row.quest);
		}
		return listed;
	}

	/** The most serious warning for this quest, or null if it is safe under these limits. */
	private String questWarning(Quest quest, Limits limits)
	{
		QuestXp worst = null;
		QuestXp.Verdict level = QuestXp.Verdict.CHOICE;
		for (QuestXp row : quests)
		{
			if (row.quest == quest)
			{
				QuestXp.Verdict verdict = row.verdict(limits, client::getSkillExperience);
				if (verdict.compareTo(level) > 0)
				{
					level = verdict;
					worst = row;
				}
			}
		}
		if (worst == null)
		{
			return null;
		}
		String skills = names(worst.affected(limits, client::getSkillExperience));
		switch (level)
		{
			case BREAKS:
				return "Don't finish " + quest.getName() + ": its " + skills + " XP would pass your limit.";
			case DONT_CLAIM:
				return quest.getName() + ": don't claim the " + skills + " XP afterwards.";
			default:
				return quest.getName() + ": check first. " + worst.note;
		}
	}

	private void checkStartedQuests(Limits limits)
	{
		for (QuestXp row : quests)
		{
			if (warnedStarted.contains(row.quest)
				|| row.verdict(limits, client::getSkillExperience) != QuestXp.Verdict.BREAKS
				|| row.quest.getState(client) != QuestState.IN_PROGRESS)
			{
				continue;
			}
			warnedStarted.add(row.quest);
			warn(questWarning(row.quest, limits));
		}
	}

	String panelText(Limits limits)
	{
		if (limits.describe().isEmpty())
		{
			return "Set your level limits in the plugin's settings.";
		}
		Map<Quest, QuestXp> worst = new EnumMap<>(Quest.class);
		for (QuestXp row : quests)
		{
			QuestXp.Verdict verdict = row.verdict(limits, client::getSkillExperience);
			// XP claimed afterwards can still be waiting on a finished quest
			if (row.quest.getState(client) == QuestState.FINISHED
				&& !(row.type == QuestXp.Type.AFTER && verdict != QuestXp.Verdict.SAFE))
			{
				continue;
			}
			QuestXp other = worst.get(row.quest);
			if (other == null || verdict.compareTo(other.verdict(limits, client::getSkillExperience)) > 0)
			{
				worst.put(row.quest, row);
			}
		}

		List<String> breaks = new ArrayList<>();
		List<String> claim = new ArrayList<>();
		List<String> check = new ArrayList<>();
		List<String> choice = new ArrayList<>();
		List<String> safe = new ArrayList<>();
		worst.forEach((quest, row) ->
		{
			String name = quest.getName();
			switch (row.verdict(limits, client::getSkillExperience))
			{
				case BREAKS:
					breaks.add(name + " (" + names(row.affected(limits, client::getSkillExperience)) + ")");
					break;
				case DONT_CLAIM:
					claim.add(name + ": " + row.note);
					break;
				case CHECK:
					check.add(name + ": " + row.note);
					break;
				case CHOICE:
					choice.add(name);
					break;
				default:
					safe.add(name);
			}
		});
		StringBuilder text = new StringBuilder("Your limits: ").append(limits.describe()).append('\n');
		section(text, "Don't finish these", breaks);
		section(text, "Don't claim this XP", claim);
		section(text, "Check first", check);
		section(text, "You choose the skill (lamps)", choice);
		section(text, "Safe under your limits", safe);
		text.append("\nOnly unfinished quests with combat or Prayer rewards are listed. "
			+ "The list may be incomplete, so check the wiki before anything you can't undo.");
		return text.toString();
	}

	private static void section(StringBuilder text, String heading, List<String> lines)
	{
		if (!lines.isEmpty())
		{
			lines.sort(String::compareTo);
			text.append('\n').append(heading.toUpperCase()).append('\n');
			lines.forEach(line -> text.append("- ").append(line).append('\n'));
		}
	}

	private static String names(List<Skill> skills)
	{
		StringBuilder text = new StringBuilder();
		for (Skill skill : skills)
		{
			text.append(text.length() == 0 ? "" : ", ").append(skill.getName());
		}
		return text.toString();
	}

	private void warn(String message)
	{
		overlay.show(message);
		chat(message);
	}

	private void chat(String message)
	{
		chatMessageManager.queue(QueuedMessage.builder()
			.type(ChatMessageType.CONSOLE)
			.runeLiteFormattedMessage(new ChatMessageBuilder().append(Color.RED, message).build())
			.build());
	}

	private static BufferedImage icon()
	{
		return ImageUtil.loadImageResource(BuildGuardPlugin.class, "panel_icon.png");
	}
}
