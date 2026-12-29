<img src="images/banner.png" alt="Player Graves: your things are safe when you die">

# Player Graves

A Minecraft Java plugin for Paper servers. When you die, your items and XP go into a grave instead of scattering on the ground. It's locked to you at first, so nobody can get there before you.

Players don't need to install anything.

<img src="images/grave.png" alt="A player's head on the grass, with Mason's grave, locked for 4m 12s and gone in 29m 12s above it">

This is a drawn preview with a made-up player, so it may look slightly different in the game.

## What it does

- Leaves your head where you died, with your name and the time left floating above it
- Right-click your grave to get everything back, with your armour and items in the slots they were in
- Keeps all of your XP too
- **Locked to you** for 5 minutes, then anyone can open it
- **Lasts 30 minutes.** After that, anything left drops on the ground
- **A compass** when you respawn that points to your grave
- **`/graves`** shows where your graves are, how far away they are and how long is left
- If you fall into the void or lava, your grave goes where you last stood safely
- Explosions, pistons, water and other players can't break graves

## With Player Waypoints

With [Player Waypoints](https://github.com/xCh4rL0ttEx/Player-Waypoints) on the server too, players with its mod see a marker on each of their own graves.

## Installing

You need a [Paper](https://papermc.io) 26.3 server with Java 25.

1. Download the `.jar` from [Releases](https://github.com/xCh4rL0ttEx/Player-Graves/releases)
2. Put it in your server's `plugins` folder
3. Restart the server

If you already have another graves plugin, take it out first so they don't fight over the same items.

## Commands

| Command | What it does | Who can use it |
|---|---|---|
| `/graves` | Lists your graves. Click one to point your compass at it. Also `/grave` | Everyone |
| `/graves <player>` | Lists someone else's graves. Click one to go there | Staff |
| `/graves reload` | Reloads the config | Staff |

Staff can open a locked grave by sneaking and right-clicking it.

## Permissions

| Permission | What it lets you do | Default |
|---|---|---|
| `graves.use` | Get a grave when you die | Everyone |
| `graves.admin` | See and visit anyone's graves, open locked ones and reload | Operators |

## Config

Everything is in `plugins/PlayerGraves/config.yml`.

| Setting | What it does | Default |
|---|---|---|
| `locked-for` | How long only the owner can open it. `0` or `forever` work too | `5m` |
| `lasts-for` | How long a grave lasts, or `forever` | `30m` |
| `when-time-runs-out` | `drop` what's left, or `delete` it | `drop` |
| `xp-percent` | How much XP goes in the grave, from 0 to 100 | `100` |
| `pvp-graves` | Make graves for players killed by other players | `true` |
| `max-graves` | Most graves a player can have, `0` for no limit | `5` |
| `compass` | Give players a compass to their grave | `true` |
| `disabled-worlds` | Worlds with no graves | none |

Every message and the text above graves can be changed too. Colours use [MiniMessage](https://docs.advntr.dev/minimessage/format.html), so `<gray>`, `<bold>` or `<#9ca3af>`. Changes to the times only affect new graves.

## Good to know

- Graves only count down while the server is running, and they last through restarts.
- If the `keepInventory` game rule is on, players keep their things and don't get a grave.
- If your inventory is full, whatever doesn't fit stays in the grave.
- Items with Curse of Vanishing are still lost, like normal.
- The compass disappears if you drop it, and once you've got your things.

## Building it

You need Java 25.

```
./gradlew build
```

The `.jar` will be in `build/libs`. GitHub also builds it after every change, and you can download it from the Actions tab.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

See [LICENSE](LICENSE) for what you can do with the code.
