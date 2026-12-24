# Sanyam: Requirements

> **Document Focus:** Behaviour of Sanyam  
> **Authority:** [`sad.md`](../../../sad.md) Section 4  
> **Current Version:** `v1.1.0`  
> **Last Updated:** `2026-12-24`  
> **Associated CR:** [`CR-2026-0012`](../../changes/CR-2026-0012-v1.2-app-blocking.md)  
> **Status:** `Active`  

Sanyam shows how the phone is used and gives gentle warnings.

## 1. Rules

- **SA-1:** Explain Usage Access before opening Android settings. Nothing is read without it.
- **SA-2:** Show total screen time and time per app for today and past days.
- **SA-3:** Compare today with the same time on earlier days, and compare weeks.
- **SA-4:** Save daily totals, because Android keeps detailed history for a limited time.
- **SA-5:** Set a daily limit and an earlier warning point for chosen apps.
- **SA-6:** Warn once at each point per day. Warnings can arrive about 15 minutes or more late, and the app says so.
- **SA-7:** Exclude the home screen and JivanOS from totals.
- **SA-8:** If access is removed, keep saved history, stop reading and offer to reconnect.
- **SA-9:** Mark days with incomplete data instead of guessing.

- **SA-10:** Blocking is experimental and off until the owner turns it on. Both accesses are explained first.
- **SA-11:** A chosen app is blocked during a running focus session, or after its daily limit.
- **SA-12:** Phone, emergency, settings and home screen apps can never be chosen or blocked.
- **SA-13:** The calm screen allows opening the app for five minutes after a wait of 20 seconds. The choice is counted without blame.
- **SA-14:** Removing an access, ending focus or turning blocking off stops it at once. Nothing is remembered that could block after a restart without a current reason.

## 2. Not included

Website tracking and reading any screen content.

---

## Revision History

| Version | Date | Author / Agent | Associated CR | Summary of Changes |
|---|---|---|---|---|
| `v1.0.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Initial proposal. |
| `v1.0.1` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0007 | Marked active after authorization and implementation. |
| `v1.1.0` | 2026-12-24 | Oushnik Bhaduri (@oushnikbhaduri) / Claude Opus 5.6 | CR-2026-0012 | Added app blocking. |
