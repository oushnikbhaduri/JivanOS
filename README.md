# JivanOS

An offline-first Android app for everyday life: tasks, time, habits, focus, screen time, sleep, goals and reflection in one calm place.

I'm building it for my own daily use. The code is public so that others can see how it is made.

> **Status:** v0.1 to v1.5 are published as [pre-releases](https://github.com/oushnikbhaduri/JivanOS/releases) and await the owner's phone tests.

| Home | Board | Task |
|---|---|---|
| ![Home with progress and today's tasks](docs/screenshots/home.png) | ![Karya board in the Indigo theme](docs/screenshots/karya.png) | ![Task page](docs/screenshots/task.png) |

| Calendar | Habits | Focus |
|---|---|---|
| ![Day timeline](docs/screenshots/calendar.png) | ![Habit rings in the Mint theme](docs/screenshots/habits.png) | ![Full-screen focus timer](docs/screenshots/focus.png) |

| Menu | Themes | Insights |
|---|---|---|
| ![Left menu](docs/screenshots/menu.png) | ![Themes in dark mode](docs/screenshots/themes.png) | ![Weekly insights](docs/screenshots/insights.png) |

*Pictures come from automated tests and show invented tasks.*

## Principles

- Works fully offline, with no account
- Personal data stays on the phone, and the internet is used only for app updates from GitHub
- Calm and supportive, without guilt or pressure
- Ten colour themes in light and dark, readable for everyone, with movement that can be reduced
- Each version adds one module that is useful every day

## Modules

| Module | Purpose | Planned |
|---|---|---|
| Karya | Tasks and projects | v0.1 |
| Calendar | Events and time blocks | v0.2 |
| Abhyasa | Habits and routines | v0.3 |
| Dhyana | Focus and actual time | v0.4 |
| Sanyam | Screen time and limits | v0.5 |
| Sankalpa | Goals and milestones | v0.6 |
| Atmachintan | Reflection and summaries | v0.7 |
| Nidra | Sleep | v1.5 |

See the [full roadmap](docs/development/development-lifecycle.md).

## How it is built

JivanOS is a native Kotlin app developed with AI assistance under written governance. Each change has an approved record, tests and a walkthrough.

**Technology:** Jetpack Compose, Material 3, Room, Kotlin coroutines and GitHub Actions

- [Architecture](sad.md)
- [Build and install](docs/runbooks/build-and-install.md)
- [Decisions](docs/decisions/INDEX.md)
- [Change Records](docs/changes/INDEX.md)
- [Instructions for AI agents](AGENTS.md)
