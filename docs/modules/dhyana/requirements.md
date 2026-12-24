# Dhyana: Requirements

> **Document Focus:** Behaviour of Dhyana  
> **Authority:** [`sad.md`](../../../sad.md) Section 4  
> **Current Version:** `v1.1.0`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0012`](../../changes/CR-2026-0012-v1.2-app-blocking.md)  
> **Status:** `Active`  

Dhyana times focus and records real effort.

## 1. Rules

- **DH-1:** Offer 25/5 and 50/10 presets, custom focus and break lengths, and an open-ended timer.
- **DH-2:** Start, pause, resume, finish early or cancel. Only one session runs at a time.
- **DH-3:** Time is calculated from saved timestamps, so closing the app or turning off the screen does not affect it.
- **DH-4:** A session survives a phone restart and asks what to do if it should already have ended.
- **DH-5:** Notify at the end of focus and breaks.
- **DH-6:** Link a session to a task or project.
- **DH-7:** Record interruptions with an optional short reason.
- **DH-8:** Show focused time by day, week and task. Breaks and pauses do not count.
- **DH-9:** Show a task's estimate beside its actual focused time.
- **DH-10:** Sessions crossing midnight are divided correctly between days.

## 2. Not included

Cross-device timers. Sanyam can block chosen apps while a session runs.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0006 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0006 | Marked active after authorization and implementation. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0012 | Pointed to app blocking in Sanyam. |
