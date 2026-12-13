# Journal and Library Review

## 1. Architectural Foundations and Synergy
The Journal Hub and Systems Library in Cairn / BloomQuest represent a unified reflective and transformational learning system. Rather than isolated note-taking or passive bookmarking, the architecture weaves user reflections directly into daily time blocking, habit cues, and compounding knowledge structures.

---

## 2. The 12 Specialist Hubs Overview

| # | Specialist Hub | Scientific / Theoretical Basis | Core Interaction & Features |
|---|---|---|---|
| 1 | **Franklin Virtues** | Benjamin Franklin's 13-week cyclic behavioral conditioning | 13 Virtues matrix, daily fault tracking, weekly focus rotation, compounding moral ledger. |
| 2 | **Library Transformation** | Active recall & generative learning (Fiorella & Mayer) | Converts passive reading into structured mental models, summaries, and action steps. |
| 3 | **Compounding Hub** | Atomic compounding & power-law skill curves (Clear & Duke) | Exponential growth visualizer, daily 1% compounding calculations, milestone logs. |
| 4 | **Domain Exploration** | Deliberate practice & domain mapping (Ericsson) | Breadth vs depth exploration trees, cross-domain synthesis nodes. |
| 5 | **Things I Learned (TIL)** | Feynman technique & immediate retrieval practice | Quick-capture micro-insights, structured tagging, automatic spaced review prompts. |
| 6 | **Systems Library** | Systems thinking & feedback loops (Meadows) | Personal operating system blueprints, habit-loop diagnostics, leverage point identification. |
| 7 | **Books Hub** | Progressive summarization (Tiago Forte) | Reading progress tracker, page/chapter bookmarks, key quotes, chapter synthesis. |
| 8 | **Videos / Video Guides** | Dual coding theory (Paivio) & multimedia learning | Sanitized video guide embeds, timestamped notes, progress persistence. |
| 9 | **Log Read** | Habit friction reduction & implementation intentions | Quick-log reading sessions, minutes read, pages completed, streak contribution. |
| 10 | **Schedule Hub** | Time blocking & cognitive load minimization (Newport) | Learning appointment scheduler, deep-work session coordination with Today screen. |
| 11 | **Study Hub** | Spaced repetition & active retrieval testing | Flashcard-like concept drills, confidence scoring, forgetting-curve interval calculation. |
| 12 | **Masterclasses** | Cognitive apprenticeship & expert modeling | Multi-part masterclass series, structured assignments, mentor feedback notes. |

---

## 3. Privacy, Storage & Synchronization
- **Local-First Privacy:** All journal notes, reflections, and learning logs are persisted strictly on-device in SQLite/Room (Native) and IndexedDB (Web).
- **Zero Cloud Leakage:** Unprompted network sync is completely disabled.
- **SSRF & URL Hardening:** External book and video references strictly verified via `validateHttpUrl()` (DEF-SEC-002), preventing script injection while supporting genuine educational embeds.
- **Rule-Based Distiller:** Generates actionable next-steps and task drafts from journal notes without transmitting notes to an AI model.
