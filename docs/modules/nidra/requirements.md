# Nidra: Requirements

> **Document Focus:** Behaviour of Nidra  
> **Authority:** [`sad.md`](../../../sad.md) Section 4  
> **Current Version:** `v1.1.0`  
> **Last Updated:** `2026-12-25`  
> **Associated CR:** [`CR-2026-0015`](../../changes/CR-2026-0015-v1.5-nidra.md)  
> **Status:** `Draft`  

Nidra (sleep) records nights with little effort and shows them calmly.

## 1. Rules

- **NI-1:** Record a night with **I'm going to bed** and **I'm awake**, or enter it by hand.
- **NI-2:** A night belongs to the day of waking up. Two nights never overlap.
- **NI-3:** Suggest a night from the phone's longest quiet time. It counts only after the owner accepts it.
- **NI-4:** Every feature except suggestions works without Usage Access.
- **NI-5:** Show the week, the average and how much the bedtime varies. Missing nights are stated and never counted as zero.
- **NI-6:** Describe and never judge. Give no medical advice.
- **NI-7:** The bedtime reminder is optional and off at first. Notifications never show sleep data.

## 2. Not included

Sleep stages, sound or movement recording, and data from a watch.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Initial draft. |
| `v1.1.0` | 2026-12-25 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0015 | Wrote the name in English script only. |
