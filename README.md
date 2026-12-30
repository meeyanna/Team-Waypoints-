<p align="center">
  <img src="src/main/resources/assets/teamwaypoints/icon.png" alt="Team Waypoints logo" width="140">
</p>

<h1 align="center">Team Waypoints</h1>

<p align="center">
  <b>See where your teammate is the moment they use <code>/tl</code>.</b><br>
  A client-side Fabric mod for Minecraft 1.21.11, made for lifesteal.net.
</p>

---

`/tl` is a lifesteal.net command that posts your coordinates in team chat. Team Waypoints reads that message and puts a waypoint there.

## Features

| | |
| --- | --- |
| **Automatic waypoints** | Made only from a teammate's `/tl` line in team chat |
| **Visible anywhere** | Shows through walls and at any distance |
| **Customizable** | Style, shape, color, size, opacity, text and sound |
| **Self-cleaning** | Removed after a set time, or when you arrive |

## Keys

| Key | Action |
| --- | --- |
| **J** | Clear all waypoints |
| **K** | Open settings |

You can change both under Options > Controls > Key Binds.

## Good to know
- Your own `/tl` is ignored.
- A new `/tl` from the same teammate moves their waypoint.
- By default, waypoints go away after 5 minutes or when you get within 5 blocks. They also clear when you change world or disconnect.
- Shards are not checked, because the game doesn't show which shard a teammate is on.
- To accept only your own team's messages, enter your team name in settings.

## Install
1. Install [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11.
2. Put the Team Waypoints jar in your `mods` folder.

## Build from source
You need Java 21.

```
git clone https://github.com/meeyanna/Team-Waypoints-.git
cd Team-Waypoints-
```

Run `gradlew.bat build` on Windows, or `./gradlew build` on macOS and Linux. The jar is created in `build/libs`.

---

<p align="center"><i>Not affiliated with or endorsed by lifesteal.net. Check the server rules before using it.</i></p>
