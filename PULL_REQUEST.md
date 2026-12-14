# Text for the Plugin Hub pull request

Only open this after you have run the in-game checklist in the README. Change anything that is
not true for what you tested.

## The file to add in your fork of runelite/plugin-hub

`plugins/build-guard`:

    repository=https://github.com/YOUR-GITHUB-NAME/build-guard.git
    commit=THE-40-CHARACTER-HASH-OF-YOUR-LATEST-COMMIT

## Title

Add Build Guard

## Description

Build Guard is for capped accounts (pures, zerkers and similar). The player sets a maximum level
for each combat skill and Prayer.

- Warns when a quest's XP reward would pass a limit, with a side panel of safe and unsafe rewards.
- Consumes some clicks that would give XP past a limit: burying and offering bones, offering and
  reanimation spells, lamp skill choice, cannon and combat dummy.
- It does not add, remove or reorder menu entries, hide widgets, or act on any player-targeted
  option. It sends no input and makes no network requests.

How it relates to existing plugins: Skiller Guard protects level 3 skillers and Attack Styles
covers combat styles. Neither sets per-skill level limits with matching quest warnings.

Tested in game: [list what you tested]

Generated-by: Claude Code
