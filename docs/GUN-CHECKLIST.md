# TaCZ per-gun checklist

Working source reviewed 2026-11-27 against the TaCZ 1.2 default pack. All 70 default displays passed the asset audit and have calibration defaults, holster defaults, a hint section and a review entry. The calibration text corrections for six guns are newer than the packaged alpha.3 JAR.

Start with **M700** and **Glock 17** for the alpha.3 dual changes. Next inspect the desktop highlights for SCAR-H, SCAR-L, AK-47, UMP45 and the two DB models in a build containing the text corrections. Then work down the new-profile rows before the remaining baseline checks.

Edit the last column in place. Record build, loader, mode, result and the affected hand or display. Carry forward partial results by case ID. A checked box means the pending item in that row has been verified. See the [master test results](TESTING-CURRENT.md) for historical results and the [model audit](generated/PROFILE-AUDIT.md) for asset details.

The action and shot columns name model nodes from the profile. A dash means no explicit node for that field. Audio counts are nonempty entries in the profile sound map reported by the audit. “Fallback” means inspect the separate pistol or native sound path when testing. A clip reference alone cannot verify playback.

## Reading the controls per gun

Use the [input and architecture diagrams](HANDLING-AND-DUAL.md) alongside this matrix. Single **B** uses holding-hand Trigger/Use and eligible offhand Use. **P/AH** adds the listed physical template and the single Advanced ownership layer. A template records implemented code, while the evidence column records what someone actually tried. In the dual column, **B** means the per-hand Button route even if the single profile supports P/AH. **Glock P** and **cycle shortcut** are narrow additions, not full Advanced support. User-authored profiles and non-default displays can differ.

## Current regressions and earlier reports

| Default gun ID | Profile variant | Single | Dual | Action / shot node | Audio | Earlier result or next check | Current result |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `tacz:m700` | BOLT | B, P/AH | B + cycle shortcut | `bullet_and_bolt` / `—` | Fallback | Single T11-03 and dual A8-AUDIO passed; A9-ADS remains open. A8-BOLT, A7-HUD passed. DW-CYCLE01–03 pending. | ☐ |
| `tacz:glock_17` | MAGAZINE | B, P/AH | B + Glock P | `slide` / `slide` | Fallback | DW23 audio and A8-TWO reported scope passed; A8-LIFE and A9-FEEDBACK pending. A6-JAM, A7-LOCK passed. A8-GLOCK partial. DW-STOW01–02 pending. | ☐ |
| `tacz:m4a1` | MAGAZINE | B, P/AH | B | `m4a1_pull` / `m4a1_bolt` | Fallback | A9-ADS pending. 0.9.2 basic handling passed. A8-AIM support passed, ADS re-entry partial. | ☐ |
| `tacz:m870` | PUMP | B, P/AH | B | `slide2` / `—` | Fallback | S01–03 passed in reported scope. Keep casing-scale check separate. | ☐ |
| `tacz:aa12` | MAGAZINE | B, P/AH | B | `charge_handle` / `bolt` | 4 mapped | A8-AUDIO passed. Check alpha.2 top-handle preview. | ☐ |
| `tacz:db_long` | DB_LONG | B, P/AH | B | `front_part` / `—` | Fallback | A8-AUDIO passed. NEW-DB pending. Verify updated zone labels/colors. | ☐ |
| `tacz:db_short` | DB_SHORT | B, P/AH | B | `front_part` / `—` | Fallback | A8-AUDIO passed. NEW-DB and NEW-DB2 pending. Verify updated zone labels/colors. | ☐ |
| `tacz:m1014` | TUBE_AUTO | B, P/AH | B | `Bolt` / `Bolt` | Fallback | A9-SUPPORT pending. A8-AIM support offset reported. Recheck support placement separately from side-bolt animation. | ☐ |
| `tacz:spas_12` | SPAS12 | B, P/AH | B | `pump` / `bolt2` | Fallback | Compare shot visuals in both pack modes. Independent side-handle zone is absent. | ☐ |
| `tacz:hk_mk23` | HK_MK23 | B, P/AH | B | `slide` / `slide` | Fallback | Check that alpha.3 manual-mode shot has no immediate cosmetic ejection. | ☐ |
| `tacz:scar_h` | MAGAZINE | B, P/AH | B | `bolt` / `bolt` | Fallback | Support loss on shot previously reported. Check each SCAR separately. Verify updated zone labels/colors. | ☐ |
| `tacz:scar_l` | MAGAZINE | B, P/AH | B | `bolt` / `bolt` | Fallback | Support loss on shot previously reported. Check each SCAR separately. Verify updated zone labels/colors. | ☐ |
| `tacz:p320` | P320 | B, P/AH | B | `slide` / `slide` | Fallback | Prior grip-fit report. Verify default display before marking calibrated. | ☐ |
| `tacz:hk_mp5a5` | SMG | B, P/AH | B | `charge_handle` / `bolt` | Fallback | 0.9.2 reported release needed for return movement. Verify current VR interaction. | ☐ |

## New physical profiles in TaCZ 1.2

| Default gun ID | Profile variant | Single | Dual | Action / shot node | Audio | Earlier result or next check | Current result |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `tacz:ak12` | MAGAZINE | B, P/AH | B | `bolt` / `bolt` | 4 mapped | Desktop fit first. Check single part motion and audio in game. | ☐ |
| `tacz:ak74m` | MAGAZINE | B, P/AH | B | `bolt` / `bolt` | 4 mapped | Desktop fit first. Check single part motion and audio in game. | ☐ |
| `tacz:hcar` | MAGAZINE | B, P/AH | B | `pulls` / `bolt` | 4 mapped | Desktop fit first. Check separate motion and audio in game. | ☐ |
| `tacz:hk_mp7a1` | MAGAZINE | B, P/AH | B | `bolt_pull` / `bolt` | 3 mapped | Desktop fit first. Check inherited motion and audio in game. | ☐ |
| `tacz:m1897` | PUMP | B, P/AH | B | `slide` / `—` | 4 mapped | Desktop fit first. Check single part motion and audio in game. | ☐ |
| `tacz:mcx_spear_lt` | MAGAZINE | B, P/AH | B | `bolt_pull` / `bolt` | 4 mapped | Desktop fit first. Check inherited motion and audio in game. | ☐ |
| `tacz:mk18` | MAGAZINE | B, P/AH | B | `mk18_pull` / `mk18_bolt` | 4 mapped | Desktop fit first. Check inherited motion and audio in game. | ☐ |
| `tacz:qr_24` | MAGAZINE | B, P/AH | B | `bolt_group` / `bolt_group` | 3 mapped | Desktop fit first. Check single part motion and audio in game. | ☐ |
| `tacz:scar_mk20` | MAGAZINE | B, P/AH | B | `bolt` / `bolt` | 4 mapped | Desktop fit first. Check single part motion and audio in game. | ☐ |
| `tacz:svd` | MAGAZINE | B, P/AH | B | `bolt_bullet` / `bolt_bullet` | 3 mapped | Desktop fit first. Check single part motion and audio in game. | ☐ |
| `tacz:tec_9` | MAGAZINE | B, P/AH | B | `bolt` / `bolt` | 4 mapped | Desktop fit first. Check single part motion and audio in game. | ☐ |
| `tacz:urgi` | MAGAZINE | B, P/AH | B | `mk18_pull` / `mk18_bolt` | 4 mapped | Desktop fit first. Check inherited motion and audio in game. | ☐ |

## Other physical profiles

| Default gun ID | Profile variant | Single | Dual | Action / shot node | Audio | Earlier result or next check | Current result |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `tacz:ak47` | MAGAZINE | B, P/AH | B | `bolt` / `bolt` | 4 mapped | Check default-display grip, preview and sound in game. Verify updated zone labels/colors. | ☐ |
| `tacz:b93r` | B93R | B, P/AH | B | `upper` / `upper` | Fallback | Check default-display grip, preview and sound in game. | ☐ |
| `tacz:cz75` | CZ75 | B, P/AH | B | `slide` / `slide` | Fallback | DW23 reload audio passed. Check default-display grip, preview and sound in game. | ☐ |
| `tacz:deagle` | DEAGLE | B, P/AH | B | `slide2` / `slide2` | Fallback | DW23 reload audio passed on Deagle; golden skin not separately confirmed. Check default-display grip, preview and sound in game. | ☐ |
| `tacz:deagle_golden` | DEAGLE_GOLDEN | B, P/AH | B | `slide2` / `slide2` | Fallback | Check default-display grip, preview and sound in game. | ☐ |
| `tacz:lonetrail` | LONETRAIL | B, P/AH | B | `breach2` / `—` | Fallback | Check default-display grip, preview and sound in game. | ☐ |
| `tacz:m1911` | M1911 | B, P/AH | B | `slide` / `slide` | Fallback | Check default-display grip, preview and sound in game. | ☐ |
| `tacz:m9a4` | M9A4 | B, P/AH | B | `upper` / `upper` | Fallback | Check default-display grip, preview and sound in game. | ☐ |
| `tacz:rhino357` | RHINO357 | B, P/AH | B | `cylinder_crane` / `—` | Fallback | A7-FIRE dual trigger passed. Check default-display grip, preview and sound in game. | ☐ |
| `tacz:taurus500` | TAURUS500 | B, P/AH | B | `cranecylinder` / `—` | Fallback | A7-FIRE dual trigger passed. Check default-display grip, preview and sound in game. | ☐ |
| `tacz:taurus943` | TAURUS943 | B, P/AH | B | `cylinder_group` / `—` | Fallback | A7-FIRE dual trigger passed. Check default-display grip, preview and sound in game. | ☐ |
| `tacz:timeless50` | TIMELESS50 | B, P/AH | B | `slide` / `slide` | Fallback | Check default-display grip, preview and sound in game. | ☐ |
| `tacz:ump45` | MAGAZINE | B, P/AH | B | `ump45_charge_handle` / `ump45_bolt` | 4 mapped | Check default-display grip, preview and sound in game. Verify updated zone labels/colors. | ☐ |

## Button-only profiles

| Default gun ID | Profile variant | Single | Dual | Action / shot node | Audio | Earlier result or next check | Current result |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `tacz:ai_awp` | BUTTON | B | B | `bolt_group` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:aug` | BUTTON | B | B | `aug_charge` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:fn_evolys` | BUTTON | B | B | `charge` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:fn_fal` | BUTTON | B | B | `pull_handle` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:g36k` | BUTTON | B | B | `pull_handle` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:hk416d` | BUTTON | B | B | `charge_handle` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:hk_g3` | BUTTON | B | B | `pull` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:hm50b` | BUTTON | B | B | `bolt` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:kar98` | BUTTON | B | B | `bolt` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:m107` | BUTTON | B | B | `bolt` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:m16a1` | BUTTON | B | B | `pull2` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:m16a4` | BUTTON | B | B | `pull2` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:m1866` | BUTTON | B | B | `lever` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:m249` | BUTTON | B | B | `pull_handle` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:m320` | BUTTON | B | B | `barrel` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:m95` | BUTTON | B | B | `m95_bolt` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:minigun` | BUTTON | B | B | `barrel_rotate` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:mk14` | BUTTON | B | B | `charger` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:mrad` | BUTTON | B | B | `bolt_fix` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:p90` | BUTTON | B | B | `pull` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:pkm` | BUTTON | B | B | `pull_handle` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:qbz_191` | BUTTON | B | B | `bolt` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:qbz_95` | BUTTON | B | B | `bolt_group` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:rpg7` | BUTTON | B | B | `—` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:rpk` | BUTTON | B | B | `bolt` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:sks_tactical` | BUTTON | B | B | `bolt` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:spr15hb` | BUTTON | B | B | `bolt_pull` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:springfield1873` | BUTTON | B | B | `door_cap` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:type_81` | BUTTON | B | B | `bolt` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:uzi` | BUTTON | B | B | `pull` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |
| `tacz:vector45` | BUTTON | B | B | `vector45_bolt` / `—` | Fallback | Check native model, reload audio and per-hand HUD in Button mode. | ☐ |

