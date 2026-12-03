# CursorESP (Fabric, Minecraft 1.21.11)

Client-side mod: draws a customizable outline around the entity under your crosshair.
Open settings with **Right Shift** (rebindable: Options > Controls > Key Binds > Miscellaneous).

## Build
**GitHub (easiest):** create a repo, upload everything, open the *Actions* tab -> "Build CursorESP" -> download the `CursorESP-jar` artifact.
**Local:** Java 21 + Gradle (`gradle build`) -> jar in `build/libs/cursoresp-1.0.0.jar` (not the `-sources` jar).

If the build fails on a version, open `gradle.properties` and copy the current values for 1.21.11 from https://fabricmc.net/develop/ .

## Install
Put the jar in `.minecraft/mods` together with Fabric API (Fabric Loader >= 0.18, Java 21).
For Lunar Client: use the mods folder shown by Lunar's own launcher UI for Fabric mods on your version.

## Config
`.minecraft/config/cursoresp.json` - color is stored as `#RRGGBB` and survives restarts.
