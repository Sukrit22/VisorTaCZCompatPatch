# Handling, hands and control ownership

**Alpha.4 update.** Dual Physical equips each selected gun automatically and gives the hotbar action to Visor. The native cycle shortcut uses the configured contextual Use/Trigger in Physical and Grip in Advanced. Single and dual server physical sessions share the slot-and-item identity check. Their interaction phases and reservation recovery remain separate. The diagrams below describe the alpha.3 baseline.

Working tree for 0.14.2-alpha.3, reviewed 2026-12-08. The diagrams describe runtime paths in this checkout. The migration diagram is a proposal. For individual model nodes, test results and outstanding checks, use the [per-gun matrix](GUN-CHECKLIST.md) and [dated test cases](TESTING-CURRENT.md).

## What runs today

```mermaid
flowchart TD
  V["Visor action and tracked hands"] --> C["ClientControls.onAction"]
  C --> D{"DualClient.active?"}
  D -->|No| S["Single route in priority order"]
  S --> J["Button jam → tactical → magazine Use"]
  J --> A["AdvancedClient: hold, transfer, toss, holster, inspect"]
  A --> P["PhysicalClient: context and interaction phase"]
  P --> B["Unclaimed gun input: native Button actions"]
  A --> SA["ServerAdvanced: one player + selected slot"]
  P --> SP["ServerPhysical / TacticalServer"]
  D -->|Yes| DC["DualClient: main and offhand slot bindings"]
  DC --> DP["DualPhysicalClient: Glock in Physical"]
  DC --> H["FourHolsters when enabled; per-hand hold, input and ADS"]
  DC --> N["DualNetwork.Input: both slots and hand states"]
  N --> SD["ServerDual: validate each hand and its actual stack"]
  SD --> O["DualGunOperator for each assigned gun"]
  SD --> DS["DualPhysicalServer for supported physical sessions"]
  O --> F["Per-slot HUD, audio, recoil and remote visuals"]
  SP --> R["Shared profiles, calibration, zones and model parts"]
  DS --> R
  P --> R
  DC --> R
```

The arrows along the single route show priority. An owner consuming an event ends dispatch. An unclaimed event on the dual route can reach Visor, but does not fall through to the addon's single route. Four Holsters can keep the dual route active while only one gun is held. Without Four Holsters, dual checks for two distinct valid hotbar slots and a recognized gun in at least one. A stowed gun leaves its hand available for eligible interactions while the inventory binding still exists.

The first Advanced and Dual client files appeared in separate commits, `64ce022` and `2c073e9`. Dual is a parallel implementation in this tree. Advanced composes with single Physical. Both single owners explicitly require dual to be inactive. On entry to dual, the server cancels the previous native reload, normalizes tactical inventory, clears the single Physical and Advanced sessions, and recovers dual reservations. The old Advanced packet is validated against the selected slot and main-hand item. Sending it for the other slot would fail validation or require changing what the player has selected.

| Responsibility | Single Advanced | Independent dual | What already transfers |
| --- | --- | --- | --- |
| Inventory and hand ownership | One selected item, with main/support/carry roles; a hand can leave the item | Independent selected slots, held flags, hotbar arbitration and per-hand operators | Gun IDs and calibration; carrying a gun with the other hand differs from binding a second inventory item |
| Physical interaction | Physical phase, contextual input and specialized sessions | Separate Glock session in Physical; M700 contextual native-cycle shortcut in Physical/Advanced | Geometry and some mechanism helpers; session lifetime and input routing differ |
| Pose and ADS | Advanced changes the pose source; single AutoAds | DualPose and DualAds evaluate each hand, including whether the other is available | Calibration data, sight geometry and model assets |
| Feedback | Single shot visuals and handling feedback | Confirmed slot feedback, independent sound timelines, recoil and remote state | Cosmetic part renderer uses the correct path's cycle value |
| Lifecycle | Selected item, VR state and player session | Slot changes, either hand stowing, stale packets, other gun still in use | Inventory and game-thread constraints; cleanup must target the affected item |

Source entry points: [client dispatch](../src/main/java/dev/visorcompat/tacz/client/ClientControls.java), [single Advanced](../src/main/java/dev/visorcompat/tacz/client/AdvancedClient.java), [single server validation](../src/main/java/dev/visorcompat/tacz/server/ServerAdvanced.java), [dual client](../src/main/java/dev/visorcompat/tacz/client/DualClient.java), [dual server](../src/main/java/dev/visorcompat/tacz/server/ServerDual.java), [shared cosmetic rendering](../src/main/java/dev/visorcompat/tacz/client/CosmeticParts.java).

## Control contract

Here A/X refer to the user's usual mapping. Code matches Visor actions, so rebinding or handedness can change the physical button.

| Situation | Current input ownership | Gap against the requested design |
| --- | --- | --- |
| Single Button | Holding-hand Use reloads. Free offhand Use selects mode when eligible. Holding-hand Trigger fires. Button jam handling has priority when applicable. | Preserve X/A equivalents and normal Visor hotbar behavior. |
| Single Physical | Gun follows its selected hand. Physical contextual grab is bound to **Use or Trigger** in settings, default Use. Physical processing precedes ordinary button fallback. | Reserve hardware Grip for Visor. Distinguish the configurable interaction called “Grab” from hardware Grip in labels. |
| Single Advanced | Visor hotbar/Grip press and release can acquire, support, transfer or stow. Context decides whether main/offhand Use or Trigger is consumed. Physical and tactical handlers participate. | Keep deliberate hand release and persistent carry state specific to this mode. |
| Dual with either hand holding a gun | Trigger and Use belong to that hand's slot. Use can reload, request native cycle, or be claimed by jam/physical handling. Grip draws/stows. | Single Button's offhand fire-select shortcut does not automatically transfer when offhand Use already belongs to another gun. |
| Dual Physical Glock | The available assisting hand can claim contextual input; both hands holding guns blocks assistance. | This dedicated physical path is enabled only for the Physical setting. Selecting Advanced does not unlock dual Glock physical parity. |
| Dual Physical/Advanced M700 | A fresh free-hand hotbar/Grip press in the configured zone can request one native cycle. Populated holster draw takes priority. | Single Advanced continuous manipulation is still separate. The shortcut currently also takes hardware Grip in Physical, contrary to the proposed control contract. |

## Proposed division

```mermaid
flowchart LR
  V["Visor binding and GUI focus"] --> M["Button / Physical / Advanced control policy"]
  M --> H["Hand ownership: selected, holding, assisting or free"]
  H --> I["Intent with item binding and acting hand"]
  I --> G["One handling session per actual inventory item"]
  G --> T["Server checks slot, item and action before TaCZ commit"]
  T --> E["State and feedback for that binding"]
  E --> UI["HUD, sound and rendering"]
  P["TOML profile capabilities and calibration"] --> M
  P --> G
```

Design for two independent items and two hands first. The **mode** defines which inputs the addon may claim and what happens on release. **Dual** defines how many items can have sessions. A second hand supporting the first gun uses the first item's session. Drawing another gun binds a second session. Stowing one releases its hand without resetting the other gun. In Physical, selection equips the item, Grip remains Visor-owned, and Use/Trigger can express contextual actions. In Button, an explicit policy must resolve fire-select when both hands hold a gun. The single-hand X/A mapping alone cannot express one independent reload and one independent selector for both guns at the same time.

Keep pure ownership and transition rules in the existing `common/core` boundary. Keep Visor event capture, hotbar reads and rendering in client integration. Keep TaCZ inventory mutations, recovery and validation in server integration. Keep packet registration and version-specific API translation in the loader targets. Shared authored integration currently lives largely under `src/main/java`; the full proposed `common/integration` tree in the [multiversion design](ARCHITECTURE-MULTIVERSION.md) is future work. A TOML descriptor supplies per-gun data. It cannot prevent two handlers consuming one button or refunding one inventory reservation twice.

Migrate incrementally. First encode the current Button mapping and the desired Physical Grip rule as ownership tests. Then route the existing single and dual Glock operations through one item-bound session while retaining the existing visible modes. Gate that step on two identical guns in different slots, either hand stowed, held-button release, deleting/replacing the bound stack, disconnect and return to flat. Next migrate M700 ownership and check the existing single Advanced passes alongside dual. Move other profile families only after their representative passes. This adds initial state and migration cost, but lets both paths share fixes. Reusing the current Advanced handlers wholesale would carry their selected-main-hand and one-player-session assumptions into dual.
