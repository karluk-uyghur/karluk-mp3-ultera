---
name: qutadghu-50-wisdom-curator
description: >-
  Dedicated curation and analysis skill/agent for extracting exactly 50 authentic,
  lightweight maxims (پەندى-نەسىھەتلەر) from the user's Qutadghu Bilik Markdown source
  files into three focused categories for the Karluk MP3 Pro Home Id Kah card.
---

# Qutadghu Bilik 50-Wisdom Curation Skill (قۇتادغۇبىلىك 50 ھېكمەت ئايرىش سىكىلى)

## Purpose
Karluk MP3 Pro is a lightweight, high-speed MP3 & Nasheed player. Full-book text,
chapter readers, and dedicated book tabs must NOT be embedded in the app. Instead,
this skill analyzes the user's source Markdown files (`public/assets/aistudio/*.md`)
and curates **exactly 50 concise, high-value maxims** by Yusuf Khass Hajib to rotate
every 10 seconds under the Id Kah (ھېيتگاھ) banner on the Home screen.

## Strict Category Quota (Total = 50)
1. **ئەخلاقىي تەربىيە (`ethics`) — 18 wisdoms**:
   Speech etiquette, humility, truthfulness, gratitude, contentment, self-restraint,
   moral character, and spiritual vigilance.
2. **سىياسەت ۋە دۆلەتچىلىك (`statecraft`) — 16 wisdoms**:
   Justice (ئادالەت), rule of law (تۆرۈ / قانۇن), fair governance, wise counsel,
   leadership responsibility, and public security.
3. **ئىجتىمائىي تۇرمۇش (`social`) — 16 wisdoms**:
   Family and child upbringing, hospitality, friendship, neighborly harmony,
   respect for scholars/artisans/laborers, and community welfare.

## Filtering & Quality Rules
- Deduplicate identical `.md` files by SHA-256 hash.
- Extract concise, self-contained maxims (key points and moral insights) rather than full chapters.
- Exclude bibliographic, linguistic, prosody, or publishing metadata sections.
- Strictly sanitize any philosophy terminology (`پەلسەپ*` / `پەيلاسوپ`) into Uyghur epic wisdom terminology (`ھېكمەت` / `ئالىم`).
- Interleave categories cleanly (`ethics` → `statecraft` → `social`) so every 10-second rotation delivers balanced thematic variety.
- Output a compact minified JSON bundle (`app/src/main/assets/karluk_qutadghu_50_wisdoms.json`, < 25 KB).

## Execution
```bash
python3 tools/qutadghu_curator_agent.py
```
