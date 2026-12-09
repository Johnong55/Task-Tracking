# KINETIC

**Tactile Dark & Kinetic Blueprint** — a 100% deterministic, rule-based, offline-first native Android progress-tracking and study-habit application built with **Kotlin, Jetpack Compose, Material 3, Room, Coroutines/Flow, Canvas API, SensorManager, Vibrator, Media3 ExoPlayer/SoundPool, and Jetpack Glance**.

Zero AI features, zero external LLM calls, zero punishing streak resets.

## Core Architecture & Features
- **Spatial Constellation / Circuit Roadmap (`ConstellationMapCanvas`):** Zoomable & pannable 2D blueprint node map with cubic Bézier traces and animated particle/light-pulse illumination upon completing nodes.
- **Tactile Focus Rituals (`HapticRotaryDial`, `KineticFocusVisualizer`):** Mechanical haptic rotary duration dial (`5m–120m` with magnetic detents), 1.5-second Press & Hold Ignition Ring with escalating vibration ramp, live Breathing Ring & Particle Sand Hourglass visualizers, and bundled offline procedural soundscapes (`Rain`, `Clockwork`, `Brown Noise`).
- **Momentum Flywheel (`MomentumFlywheelEngine`, `MomentumFlywheelGauge`):** Anti-burnout angular velocity model (`0–2400 RPM`, `1.00x–2.50x` multiplier) with gentle 15% per-day deceleration instead of resetting to zero.
- **Gyroscope 3D Relic Vault (`Modifier.gyroscope3DRelic`, `GyroscopeRelicCard`):** Collectible geometric milestone artifacts driven by `SensorManager` tilt with real-time 3D perspective and dynamic specular glare.
- **Curriculum Builder & Quick Split (`QuickSplitScheduler`):** Rule-based calendar distributor that evenly spreads remaining nodes across available days up to the deadline.
- **Local Analytics Bento (`AnalyticsCalculator`, `BentoAnalyticsCharts`):** 16-week activity heatmap, 24-hour circadian peak productivity spectrum, and plan completion velocity tachometer gauge.
- **Glance Home Screen Widget (`KineticGlanceWidget`):** Live Flywheel RPM, next unlocked node, and 1-tap launch into Focus Mode.

## Build & Verify
```bash
./gradlew testDebugUnitTest assembleDebug
```