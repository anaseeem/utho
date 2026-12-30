# Utho. Bed to Strong

Native Kotlin + Jetpack Compose Android fitness app built for a lazy beginner
who lies in bed all day. No gym, no equipment, no account, no ads, offline.

## What it does

- **Bed Start, 2 minutes.** Exercise without getting up. Counts as a full day.
- **Floor, 8 minutes** and **Strong, 22 minutes** in A/B/C rotation.
- **Posture Reset, 6 minutes daily** for the phone hunch.
- **Guided Kegel** with voice squeeze and relax cues.
- **Animated skeletal illustrations** for all 20 exercises, joint by joint,
  with the target muscle glowing amber.
- **Why, benefit and form details** collapsed behind an expand, so the focus
  stays on animation and reps.
- **Voice coach.** Ready, 3, 2, 1, go. Counts reps out loud, says stop,
  rest, start again. Hands-free rest loop.
- 12-week progression, energy picker, streak and XP with rescue days,
  reminders, monthly strength test.

## Tech

Kotlin, Jetpack Compose, Material 3, Canvas skeletal animation,
MediaPlayer voice clips, SharedPreferences persistence, AlarmManager
reminders. Min Android 8 (API 26), target Android 15 (API 35).

## Build

Needs JDK 17 and Android SDK 35.

```bash
./build.sh
```

Voice clips are generated with Edge TTS and kept out of git as binaries:

```bash
pip install edge-tts
python3 scripts/generate-voice.py
```

That writes the clips into `app/src/main/res/raw/`.

## Design rule

Two minutes counts. Never miss twice. Stop 2 reps before failure.
Pain is information, not weakness.
