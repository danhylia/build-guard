# Build Guard

A RuneLite plugin for pures, zerkers, skillers and other capped accounts. You set the highest
level you want in Attack, Strength, Defence, Hitpoints, Ranged, Magic and Prayer, and you can
block all XP in any skill. The plugin warns you before quests would take you past a limit, and
cancels clicks that would.

**Status:** tested in game on a normal account using the checklist below, by setting limits
below current levels.

**It cannot fully protect an account.** Treat it as a second pair of eyes, not a lock.

## Settings

99 means no limit, which is the default, so nothing happens until you set one.

**Block all XP** has a tick box for every skill. A ticked skill is treated as if it can gain no XP
at all: the clicks below that would train it are cancelled, and so are lamps for it.

Settings belong to
your RuneLite profile, not to one account: use a separate profile for your main.

## Cancels the click

A cancelled click does nothing, and a red message says why. Menu options are never removed, and
nothing you do to another player is touched.

| Action | When it is cancelled |
| --- | --- |
| Bury or scatter | That bone or ash would pass your Prayer limit |
| Bones or ashes used on an altar (or any object but a bank) | Everything of that kind you carry would pass it |
| "Offer" options, Ectofuntus, libation bowl | Within 2,500 Prayer XP of the limit, or more if you carry a lot |
| Offering spells and reanimation | Within 1,350 (spells) or 1,600 (reanimation) Prayer XP |
| XP lamp or tome skill choice | A lamp of your "biggest lamp" size (default 100,000) would pass the limit |
| Cannon: fire, load or use cannonballs | Within 4,000 Ranged XP |
| Combat dummy | Within 50 Attack XP |
| Casting a spell | Within 500 Magic XP, or Magic set to no XP |
| Attacking or casting on a monster | Your attack style trains a skill set to no XP, or one within 2,000 XP of its limit (Hitpoints counts for every style) |
| Attacking during a Slayer task | Slayer is set to no XP |
| Skilling clicks (see below) | That skill is set to no XP |
| A product in a "how many?" window | The product, the window title or the click that opened it points to a skill set to no XP |

Skilling clicks that are recognised: chopping, mining, fishing spots, pickpocketing and stalls,
lighting logs and Wintertodt braziers, cooking on a fire or range, smelting and smithing, jewellery
and glass at a furnace, chisel, needle, glassblowing and spinning, fletching with a knife, bow
string or feathers, cleaning herbs and making potions, crafting runes, laying traps and catching
creatures, building, raking, planting and harvesting patches, Agility course and Hallowed Sepulchre
obstacles (shortcuts are left alone), getting a Slayer task, and boarding a boat from a gangplank,
trimming sails and deploying hooks or nets for Sailing.

Estimates lean towards cancelling too much. Each group can be switched off.

## Warns only

- **Quests.** A banner when you open the journal of a quest whose reward would pass a limit, and
  again if it shows as started. A side panel lists unsafe, safe and "you choose" rewards. Quest
  rewards cannot be reliably blocked.
- **Getting close** while training (default: within 1,000 XP).
- **Bonecrusher or ash sanctifier** carried or worn near your Prayer limit. There is no click to
  cancel.

## Not covered

- Keyboard shortcuts (space bar or number keys) in a "how many?" window. The game sends these
  without a click, so they can't be cancelled. Click the product instead.
- XP from damage you didn't start with a click: retaliation, thralls, recoil, and spells or
  weapons whose XP doesn't follow the selected style (some powered staves and special attacks).
- Sailing XP once you are already on your boat, apart from trimming and deploying.
- Agility shortcuts that do give a little XP.
- If a skill set to no XP gains XP anyway, a red message says so once.
- Minigame reward shops (Pest Control, Soul Wars), Tears of Guthix after the quest, Barbarian
  Fishing, shade pyres.
- Rewards where you pick the skill in a chat dialogue rather than the lamp window.
- Miniquests that RuneLite does not list, such as Knight Waves.

## The quest list

`quest_xp.tsv` comes from Quest Helper (see `NOTICE`). Fixed XP amounts were cross-checked against
the OSRS Wiki's tables on 14 December 2026. Lamp and conditional rewards were not separately
checked. New quests need adding by hand.

## Build and run

Needs Java 11.

    ./gradlew build     # compile and test
    ./gradlew run       # start RuneLite with the plugin (Windows: gradlew.bat run)

With a Jagex account, follow RuneLite's "Using Jagex Accounts" wiki page first.

## In-game checklist

You do not need a pure. Set a limit **below** your current level and that skill counts as full.

1. Prayer limit 1: bury bones. The click is cancelled and a message appears.
2. Use bones on an altar, and try an offering or reanimation spell. Cancelled.
3. Use bones on a bank deposit box, and bank normally. **Not** cancelled.
4. Defence limit 1: open an XP lamp. Clicking Defence is cancelled. Check that Confirm cannot give
   a skill you were not able to select.
5. Ranged limit 1: try to fire a cannon. Attack limit 1: hit a dummy.
6. Open the journal of an unfinished quest from the side panel's "Don't finish" list. A banner
   appears. (A quest you have already finished will not warn.)
7. Tick Woodcutting under "Block all XP" and try to chop a tree. Cancelled with a message. Do the
   same for one or two other skills you train often.
8. Tick Defence and attack a monster on a defensive or longrange style. Cancelled. Switch to
   aggressive: allowed.
9. Tick Herblore and open a "how many?" window for unfinished potions. Clicking the product is
   cancelled.
10. Set all limits to 99 and untick every skill. Nothing is cancelled and nothing warns.
