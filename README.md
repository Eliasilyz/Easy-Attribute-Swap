# Easy Attribute Swap (Fabric, Minecraft 26.3)

A client-side mod. When you click, the mod automatically switches to a different hotbar slot **before** the action is sent, then returns to the original slot. This is used for "attribute swapping" (e.g., combining the damage attributes of a sword/axe with the enchantments/effects of a mace—such as Breach or Density).

## How to use
1. Place the item whose **attributes** you want to use (e.g., a sword or axe) in the *Main slot* (default: slot 1).
2. Place the item whose **enchantments/effects** you want to use (e.g., a mace) in the *Swap slot* (default: slot 2).
3. Select the *Main slot* and left-click (to attack) — the mod will automatically swap the item and then switch back.

## Keybinds (can be changed under Options > Controls > Key Binds > Easy Attribute Swap)
| Key | Function |
|---|---|
| G | Toggle ON/OFF |
| H | Open settings menu |

## How it works
- Left-click = "Ghost swap": The client-side hotbar switches to the *Swap slot* (the game registers that item as being in use—useful for spear lunges or jabs), while the server-side state is reverted to the original slot within the same tick, ensuring that your attack cooldown does not reset.
- Right-click (hold mode) = The swap remains active as long as the right-click button is held down (useful for actions like charging a spear, drawing a bow, or eating); it reverts to the original slot once the button is released. ## Settings (also available in .minecraft/config/attributeswap.json)
- Auto Swap ON/OFF
- Trigger: Left-Click / Right-Click / Both
- Main slot & Swap slot (1-9)
- Return delay (in ticks) for left-click and right-click (0 = in the same tick)
- From main slot only (if OFF, swaps from any slot and returns to the original slot)
- Swap when breaking blocks (default: OFF)

## Build
Requires JDK 25.
```
gradle wrapper --gradle-version 9.6.0   # run once to generate gradlew
./gradlew build                         # output: build/libs/attributeswap-1.0.0.jar
./gradlew runClient                     # test directly
```
Place the JAR file into your mods folder, along with Fabric API 26.3.