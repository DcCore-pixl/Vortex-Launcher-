# Vortex Launcher — Dashboard UI

![Vortex dashboard](vortex-dashboard-preview.png)

The launcher's landing screen ("Dashboard") was rebuilt to match the Vortex V2
design. It is a **pure presentation layer**: every control is still bound to the
same launcher state that the historical `MainMenuFragment` used, so launch,
account switching, instance selection and modpack installation behave exactly
like before.

## Where things live

| Concern | File |
|---|---|
| Dashboard layout (tablet/landscape) | `res/layout-land/fragment_launcher.xml` |
| Dashboard layout (phone/portrait) | `res/layout/fragment_launcher.xml` |
| Wiring / behaviour | `java/net/kdt/pojavlaunch/fragments/MainMenuFragment.java` |
| Palette | `res/values/colors_vortex.xml` |
| Metrics (density buckets) | `res/values{,-w900dp,-w1200dp}/dimens_vortex.xml` |
| Copy | `res/values/strings_vortex.xml` |
| Drawables / icons | `res/drawable/vx_*.xml` |
| Background art | `res/drawable-xxhdpi/vortex_bg.webp` (2560×1440), `res/drawable-xxxhdpi/vortex_bg.webp` (3840×2160) |
| Hero + logo art | `res/drawable-nodpi/vortex_hero.webp` (1400 px tall), `res/drawable-nodpi/vortex_logo.webp` (256 px) |
| Source art (lossless masters) | `assets_src/vortex_hero.png` (2808×1600), `assets_src/vortex_logo.png` (512×512) |
| Host shell (no more duplicate top bar) | `res/layout{,-land}/activity_pojav_launcher.xml` |

## "4K graphics"

The background is authored at **3840×2160** and shipped in the `xxxhdpi` bucket,
so a 4K-class display decodes the full-resolution nebula while phones only pay
for the 2560×1440 variant. Because the artwork lives in the density buckets
instead of `drawable-nodpi`, Android picks the right one automatically.

Vector icons (`vx_ic_*`) are resolution-independent by construction, and the
panel chrome (glass cards, glows, pill buttons) is drawn with gradients rather
than bitmaps, so nothing in the UI is resolution-bound.

## Layout anatomy

```
┌──────────────────────────────────────────────────────────────────────────┐
│ logo  Vortex Launcher v2   Dashboard Instances Mods Packs Servers   ◉●●● │ account │
├──────┬───────────────────────────┬───────────────────────────────────────┤
│ rail │                           │  FEATURED PACKS                       │
│  ◱   │        hero figure        │  ┌───────────────────────────────┐    │
│  ▤   │      (nebula 4K bg)       │  │ POPULAR  [Pack name]  Install │    │
│  ⬡   │                           │  └───────────────────────────────┘    │
│  ▨   │      [instance capsule]   │  NEWS & UPDATES                       │
│  ▧   │  [skin/outfit/cape/armor] │  UPDATE / PATCH NOTES / View all      │
│  ♥   │                           │  Ready to launch ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓  │
│  ⚙   │                           │  ┌─────────── LAUNCH ────────────┐    │
└──────┴───────────────────────────┴───────────────────────────────────────┘
```

## What each control does

| Control | Behaviour |
|---|---|
| **LAUNCH** | `ExtraConstants.LAUNCH_GAME` — identical path to the old Play button, including "no instance"/"no account" validation. Long-press opens the instance editor. |
| **Instance capsule** | The real `mcVersionSpinner` (profiles, modded versions, "create profile"). |
| **Edit (⌗)** | `mcVersionSpinner.openProfileEditor()` → `ProfileEditorFragment`. |
| **Account card** | The real `mcAccountSpinner` in compact mode (avatar only). Tap = account dropdown, long-press = auth method picker. The name label mirrors the signed-in account. |
| Mods / Packs / search / featured pack / install | `SearchModFragment` (CurseForge + Modrinth modpacks). |
| Settings (rail + nav + logo area) | `LauncherPreferenceFragment`. |
| Resource packs (rail) | `CustomControlsActivity`. |
| Servers | Opens the current instance's game directory. |
| Skins / Themes | Profile editor / settings. |
| Skin & Outfit swatches | Cosmetic selection state (white ring), as in the mock. |
| Cape / Armor | Placeholder toast — not part of the launcher model yet. |
| "Ready to launch" meter | Reflects instance validity and running tasks (`ProgressKeeper`). |
| News rows / View all news | Wiki / news page. |
| GitHub / Discord | Repo home and Discord invite. |

## Notes for reviewers

* The activity no longer hosts an account spinner or settings button — the
  fragment owns its own top bar, so `LauncherActivity` resolves the current
  account through `PojavProfile` instead of the removed spinner.
* `mcAccountSpinner` gained an opt-in `setCompactMode(boolean)`; existing call
  sites are unaffected.
* `res/layout-land/fragment_launcher.xml` puts the featured/news column inside a
  `ScrollView` above a pinned launch block, so short landscape screens (phones)
  never clip the launch button.
* The background art was generated for this UI and is stored losslessly under
  `assets_src/` (import-friendly masters, not packaged into the APK).
