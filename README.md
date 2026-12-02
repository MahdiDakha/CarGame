<div align="center">

# 🏎️ CarGame

### Three lanes. Three lives. One goal: keep driving.

An Android arcade game built with Kotlin and XML layouts.
Dodge falling rocks, switch lanes, and beat your score.

**Kotlin · Android · AppCompat · XML Layouts**

</div>

---

## Overview

CarGame is a lane-based driving game with simple touch controls.
Move between three lanes to avoid incoming obstacles. Each collision
costs one life, and the run ends when all three lives are lost.

The project demonstrates Android view manipulation, timed game updates,
collision detection, and lifecycle-aware callbacks.

## Features

- **Three-lane movement** — steer using left and right arrow buttons.
- **Random obstacles** — rocks appear and move down the road.
- **Collision detection** — checks for hits as obstacles advance and the car changes lanes.
- **Three-life system** — heart icons show remaining lives.
- **Score tracking** — earn points for obstacles that pass without a collision.
- **Collision feedback** — vibration on supported devices and on-screen messages.
- **Restart flow** — view the final score and start another run.
- **Vector graphics** — scalable car and interface assets.
- **Lifecycle handling** — game callbacks stop when the activity is no longer visible.

## How to Play

| Action | Control |
| --- | --- |
| Start a run | Tap the start button |
| Move left | Tap the left arrow |
| Move right | Tap the right arrow |
| Play again | Tap **Try Again** after game over |

You begin with **three lives**. Avoid rocks to increase your score.
Colliding with a rock removes one life; losing all three ends the run.

## Getting Started

### Requirements

- Android Studio compatible with the project's Gradle configuration.
- The Android SDK required by the app module.
- A compatible Android device or emulator.

Use the SDK and build-tool versions defined in the project configuration.

### Run from Android Studio

1. Clone or download this repository.
2. Open the project root in Android Studio.
3. Allow Gradle synchronization to finish.
4. Install any required SDK components when prompted.
5. Select the `app` run configuration.
6. Choose a device or emulator and click **Run**.

### Build from the Terminal

Run the following command from the project root.

**Windows — PowerShell**

```powershell
.\gradlew.bat :app:assembleDebug
```

**macOS / Linux**

```bash
./gradlew :app:assembleDebug
```

The generated debug APK is located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Project Structure

```text
app/src/main/
├── java/com/example/cargame/
│   └── MainActivity.kt          # Game state, controls, collisions, and lifecycle
└── res/
    ├── drawable/               # Vector graphics and UI backgrounds
    ├── layout/
    │   └── activity_main.xml   # Road, controls, score, and game-over overlay
    └── values/                 # Strings, colors, and dimensions
```

## How It Works

The road is divided into **three lanes**, each containing **six rows**.
Obstacles move through these rows on a timed callback.

On each game update:

1. Existing obstacles advance or leave the road.
2. Successfully avoided obstacles increase the score.
3. Collision detection checks the player's lane and the final row.
4. New obstacles spawn at regular intervals.
5. The next update is scheduled while the game is active.

Collision checks also run after steering, so moving into an occupied
final-row cell registers a hit immediately.

The game logic currently lives in `MainActivity.kt`, while
`activity_main.xml` defines the screen layout.

## Lifecycle Behavior

Pending game callbacks are removed in `onStop()`. An active run resumes
in `onStart()` when the same activity instance returns to the foreground.

Game state is currently held in memory. Restoring a run after activity
recreation or process termination would require additional state persistence.

## Development Ideas

Potential future improvements:

- High-score persistence.
- Difficulty levels and adjustable game speed.
- Sound effects and audio settings.
- Saved game state across activity recreation.
- Separate game logic for easier unit testing.
- Additional cars and obstacle designs.

---

<div align="center">

**Stay alert. Switch lanes. Keep driving. 🏁**

</div>
