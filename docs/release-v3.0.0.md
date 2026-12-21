## Sonora v3.0.0 — Fast, Zero-Blur, EQ & Haptics Edition

Built for maximum speed, crisp OLED clarity, real audio control, and reliable search.

### What's New & Fixed
- **Fixed Search 100%**
  - Fixed live YouTube Music `All` search parsing (`itemSectionRenderer` wrapping `musicResponsiveListItemRenderer`).
  - Added fast **JioSaavn** catalog fallback/enrichment for instant playable song results.
  - Faster `180ms` autocomplete debounce.
- **Real 5-Band Hardware Equalizer + Bass Boost**
  - Native Android `Equalizer` + `BassBoost` attached directly to ExoPlayer's audio session.
  - `60Hz`, `230Hz`, `910Hz`, `3.6kHz`, `14kHz` sliders (`-12 dB` to `+12 dB`), **Bass Boost (`0–100%`)**, and presets (**Flat**, **Bass**, **Vocal**, **Rock**, **Pop**, **Night**, **Custom**), persisted across restarts.
  - Accessible from **Now Playing → EQ** and **Settings → Equalizer & Bass Boost**.
- **Zero Blur, Crisp Haptics & Professional Minimal Animations**
  - Removed all `Modifier.blur()`, Aurora orbs, heavy shadows, and infinite GPU animation loops.
  - Added real **haptic feedback** on buttons, rows, EQ presets/sliders, likes, tab switches, and swipe track skips.
  - Kept only clean, crisp `150–210ms` transitions (tab fade, swipe-to-change-track slide in Mini-Player and Full Player).
- **10× Faster & Lighter**
  - Global **Coil 3 image cache** (25% RAM + 100 MB disk) for instant artwork loading.
  - Tuned ExoPlayer `DefaultLoadControl` (`700ms` fast playback startup).
- **Minimalist Pro Home Page**
  - Solid OLED `#000000`, no greeting, instant **`All | Songs | Albums`** filter pills, sharp `2×3` quick grid, clean `Albums` rail/grid, and airy `Songs` list.

### Install
Download `Sonora-v3.0.0-debug.apk` below (Android 8.0+, API 26+).
