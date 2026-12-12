#!/usr/bin/env python3
"""
Karluk Qutadghu Bilik 50-Wisdom Curator Agent (قۇتادغۇبىلىك 50 ھېكمەت ئايرىش ئېجېنتى)

Implements `tools/qutadghu_50_wisdom_skill.md`:
- Reads the user's Qutadghu Bilik Markdown source files in `public/assets/aistudio/*.md`
- Deduplicates identical source files by SHA-256
- Extracts concise, authentic maxims (پەندى-نەسىھەتلەر) — NEVER the full book
- Classifies and selects EXACTLY 50 wisdoms across the 3 required categories:
    1. ethics     (ئەخلاقىي تەربىيە)       -> 18 wisdoms
    2. statecraft (سىياسەت ۋە دۆلەتچىلىك)  -> 16 wisdoms
    3. social     (ئىجتىمائىي تۇرمۇش)      -> 16 wisdoms
- Outputs a compact, ultra-lightweight JSON file at:
    app/src/main/assets/karluk_qutadghu_50_wisdoms.json
"""

import glob
import hashlib
import json
import os
import re
from pathlib import Path

SOURCE_GLOB = "public/assets/aistudio/*.md"
OUTPUT_JSON = "app/src/main/assets/karluk_qutadghu_50_wisdoms.json"

QUOTAS = {
    "ethics": 18,
    "statecraft": 16,
    "social": 16,
}

ETHICS_KEYWORDS = [
    "ئەخلاق", "تىل", "سۆز", "ئەدەپ", "كەمتەر", "قانائەت", "ھەيا", "سەۋر",
    "ۋاپا", "نەپس", "توۋا", "ئاخىرەت", "پەزىلەت", "بىلىم", "ئەقىل",
    "ياخشىلىق", "راستچىل", "يالغان", "تەكەببۇرلۇق", "ئاچكۆزلۈك", "تەربىيە",
    "سۈكۈت", "ئىنساپ", "ۋىجدان", "پاكلىق", "شۈكۈر", "ئۆلۈم", "غەپلەت",
    "نەسىھەت", "ۋەسىيەت", "ياخشى ئىسىم", "غەزەپ", "مۇلايىم",
]

STATECRAFT_KEYWORDS = [
    "دۆلەت", "قانۇن", "تۆرۈ", "ئادالەت", "سىياسەت", "ئىلىگ", "بەگ", "ۋەزىر",
    "سۇ باشلار", "ھاجىپ", "باشقۇرۇش", "ئىدارە", "سەلتەنەت", "خاقان",
    "ھۆكۈمران", "پۇقرا", "ئوردا", "ئامانلىق", "ئەلچى", "كاتىپ", "خەزىنىدار",
    "سەركەردە", "زۇلۇم", "باراۋەر", "مەسئۇلىيەت", "ئەمەلدار", "تەخت",
    "ئەسكەر", "قوشۇن", "باج", "قانۇنشۇناسلىق",
]

SOCIAL_KEYWORDS = [
    "ئائىلە", "پەرزەنت", "بالا", "ئوغلى", "توي", "خوتۇن", "ئايال", "مېھمان",
    "دوست", "جامائەت", "خەلق", "جەمئىيەت", "مۇناسىۋەت", "ھۈنەرۋەن", "دېھقان",
    "سودىگەر", "چارۋىچى", "ئالىم", "تېۋىپ", "قوشنا", "كەمبەغەل", "يېتىم",
    "مۇئامىلە", "خىزمەتچى", "ھەمكارلىق", "ئاۋام", "زىياپەت", "ئىجتىمائىي",
    "تۇرمۇش", "ئەمگەك", "تىرىكچىلىك", "مېھىر", "سېخىيلىق", "مەردلىك",
]

EXCLUDE_HINTS = [
    "كىرىش سۆز", "مۇندەرىجە", "ئىلاۋە", "تەرجىمىھال", "تىلشۇناسلىق",
    "ئىملا", "ۋەزن", "قافىيە", "قوليازما", "نەشرى", "مۇزىكا", "ئاسترونومىيە",
    "بەدىئىي قۇرۇلما", "شېئىرىي شەكىل", "نەشرىياتى", "تەتقىقات تارىخى",
    "تەرجىمە قىلىنىشى", "فونېتىكا", "گرامر", "ئارۇز",
]


def sanitize_text(text: str) -> str:
    cleaned = text.strip()
    cleaned = re.sub(r"\(پەلسەپىۋى رومان\)", "(ئۇيغۇرلارنىڭ داستانى)", cleaned)
    cleaned = re.sub(r"پەلسەپىۋى رومان", "ئۇيغۇرلارنىڭ داستانى", cleaned)
    cleaned = re.sub(r"پەلسەپىۋى", "ھېكمەتلىك", cleaned)
    cleaned = re.sub(r"پەلسەپەۋى", "ھېكمەتلىك", cleaned)
    cleaned = re.sub(r"پەلسەپىسىنىڭ", "ھېكمىتىنىڭ", cleaned)
    cleaned = re.sub(r"پەلسەپىسىنى", "ھېكمىتىنى", cleaned)
    cleaned = re.sub(r"پەلسەپىسىگە", "ھېكمىتىگە", cleaned)
    cleaned = re.sub(r"پەلسەپىسىدە", "ھېكمىتىدە", cleaned)
    cleaned = re.sub(r"پەلسەپىسى", "ھېكمىتى", cleaned)
    cleaned = re.sub(r"پەلسەپە", "ھېكمەت", cleaned)
    cleaned = re.sub(r"پەلسەپ\w*", "ھېكمەت", cleaned)
    cleaned = re.sub(r"پەيلاسوپ", "ئالىم", cleaned)
    cleaned = re.sub(r"`([^`]+)`", r"\1", cleaned)
    cleaned = re.sub(r"\*\*([^*]+)\*\*", r"\1", cleaned)
    cleaned = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", cleaned)
    cleaned = re.sub(r"\s+", " ", cleaned).strip()
    return cleaned


def clean_maxim(raw: str) -> str:
    text = sanitize_text(raw)
    # Remove leading bullet/number markers
    text = re.sub(r"^[\-\*\d\.\)\s]+", "", text).strip()
    # Keep concise, readable wisdom under ~195 chars ending cleanly
    if len(text) > 195:
        cut = text[:192]
        sep = max(cut.rfind("."), cut.rfind("؛"), cut.rfind("،"))
        text = (cut[: sep + 1] if sep > 95 else cut.rstrip() + "…").strip()
    return text


def clean_title(raw: str) -> str:
    title = sanitize_text(raw)
    # Strip verbose chapter prefixes if too long while preserving meaning
    if len(title) > 74:
        cut = title[:72]
        sep = max(cut.rfind("—"), cut.rfind(":"), cut.rfind("،"), cut.rfind(" "))
        title = (cut[:sep] if sep > 35 else cut).strip(" -—:")
    return title


def extract_candidates(path: str) -> list[dict]:
    raw = Path(path).read_text(encoding="utf-8")
    source_label = "قۇتادغۇبىلىك"
    if "قانۇن" in raw[:400]:
        source_label = "«قۇتادغۇبىلىك» ۋە قانۇن"
    elif "خەزىنىسى" in raw[:400]:
        source_label = "«قۇتادغۇ بىلىك» خەزىنىسى"
    else:
        source_label = "قۇتادغۇبىلىك داستانى"

    blocks = re.split(r"(?m)^###\s+", raw)
    candidates = []

    for block in blocks[1:]:
        lines = block.strip().splitlines()
        if not lines:
            continue
        header = lines[0].strip()
        link_m = re.search(r"\[([^\]]+)\]\(([^)]+)\)", header)
        chapter_title = clean_title(link_m.group(1) if link_m else header)

        if any(h in chapter_title for h in EXCLUDE_HINTS):
            continue

        body = "\n".join(lines[1:])

        # Collect numbered key points (highest-signal concise maxims)
        points = []
        for m in re.finditer(r"(?m)^\s*[1-6]\.\s+(.+)$", body):
            pt = clean_maxim(m.group(1))
            if 32 <= len(pt) <= 210 and not any(h in pt for h in EXCLUDE_HINTS):
                points.append(pt)

        # Also extract concise sentences from summary if chapter has few points
        sum_m = re.search(
            r"(?:تەپسىلىي خۇلاسە|قىسقىچە مەزمۇنى)\s*:\*\*\s*(.+?)(?=\n-\s+\*\*|\n---|\Z)",
            body,
            re.DOTALL,
        )
        if sum_m and len(points) < 2:
            summary_clean = sanitize_text(sum_m.group(1))
            for sent in re.split(r"(?<=[\.؟!])\s+", summary_clean):
                s = clean_maxim(sent)
                if 42 <= len(s) <= 195 and not any(h in s for h in EXCLUDE_HINTS):
                    points.append(s)
                    if len(points) >= 3:
                        break

        for idx, maxim in enumerate(points):
            combined = f"{chapter_title} {maxim}"
            e_score = sum(2 for k in ETHICS_KEYWORDS if k in maxim) + sum(1 for k in ETHICS_KEYWORDS if k in chapter_title)
            st_score = sum(2 for k in STATECRAFT_KEYWORDS if k in maxim) + sum(1 for k in STATECRAFT_KEYWORDS if k in chapter_title)
            so_score = sum(2 for k in SOCIAL_KEYWORDS if k in maxim) + sum(1 for k in SOCIAL_KEYWORDS if k in chapter_title)

            best_score = max(e_score, st_score, so_score)
            if best_score < 2:
                continue

            # Assign primary category with slight preference to social when tied (harder to saturate)
            if so_score >= st_score and so_score >= e_score and so_score >= 2:
                category = "social"
            elif st_score >= e_score:
                category = "statecraft"
            else:
                category = "ethics"

            candidates.append(
                {
                    "title": chapter_title,
                    "text": maxim,
                    "source": source_label,
                    "category": category,
                    "scores": {
                        "ethics": e_score,
                        "statecraft": st_score,
                        "social": so_score,
                    },
                    "best_score": best_score,
                    "point_idx": idx,
                }
            )

    return candidates


def is_near_duplicate(text: str, chosen_texts: list[str]) -> bool:
    norm = re.sub(r"[^\w\u0600-\u06FF]+", "", text)
    if len(norm) < 20:
        return True
    prefix = norm[:42]
    words_a = set(re.findall(r"[\u0600-\u06FF]{3,}", text))
    for existing in chosen_texts:
        norm_e = re.sub(r"[^\w\u0600-\u06FF]+", "", existing)
        if prefix == norm_e[:42]:
            return True
        words_b = set(re.findall(r"[\u0600-\u06FF]{3,}", existing))
        if words_a and words_b:
            overlap = len(words_a & words_b) / min(len(words_a), len(words_b))
            if overlap >= 0.72:
                return True
    return False


def curate_50() -> None:
    md_paths = sorted(glob.glob(SOURCE_GLOB))
    seen_hashes = set()
    all_candidates = []

    for path in md_paths:
        h = hashlib.sha256(Path(path).read_bytes()).hexdigest()
        if h in seen_hashes:
            continue
        seen_hashes.add(h)
        all_candidates.extend(extract_candidates(path))

    picked_by_cat: dict[str, list[dict]] = {cat: [] for cat in QUOTAS}
    chosen_texts: list[str] = []
    title_usage: dict[str, int] = {}

    # Fill each category quota with top-scoring diverse maxims (max 2 per chapter title for variety)
    for cat in ("social", "statecraft", "ethics"):
        quota = QUOTAS[cat]
        # Primary matches first, then strong secondary matches for this category
        ranked = sorted(
            [c for c in all_candidates if c["scores"][cat] >= 2],
            key=lambda c: (
                0 if c["category"] == cat else 1,
                -c["scores"][cat],
                c["point_idx"],
                -len(c["text"]),
            ),
        )
        for max_per_title in (1, 2, 3):
            if len(picked_by_cat[cat]) >= quota:
                break
            for cand in ranked:
                if len(picked_by_cat[cat]) >= quota:
                    break
                if title_usage.get(cand["title"], 0) >= max_per_title:
                    continue
                if is_near_duplicate(cand["text"], chosen_texts):
                    continue
                picked_by_cat[cat].append(
                    {
                        "category": cat,
                        "title": cand["title"],
                        "text": cand["text"],
                        "source": cand["source"],
                    }
                )
                chosen_texts.append(cand["text"])
                title_usage[cand["title"]] = title_usage.get(cand["title"], 0) + 1

    # Interleave categories cleanly: ethics -> statecraft -> social -> repeat
    interleaved = []
    order = ["ethics", "statecraft", "social"]
    ptrs = {cat: 0 for cat in order}
    while len(interleaved) < 50:
        progressed = False
        for cat in order:
            if ptrs[cat] < len(picked_by_cat[cat]) and len(interleaved) < 50:
                item = picked_by_cat[cat][ptrs[cat]]
                ptrs[cat] += 1
                interleaved.append(item)
                progressed = True
        if not progressed:
            break

    assert len(interleaved) == 50, f"Expected 50 wisdoms, got {len(interleaved)} ({ {k: len(v) for k, v in picked_by_cat.items()} })"

    wisdoms_out = []
    for idx, item in enumerate(interleaved, start=1):
        wisdoms_out.append(
            {
                "id": idx,
                "category": item["category"],
                "title": item["title"],
                "text": item["text"],
                "source": item["source"],
            }
        )

    payload = {
        "skill": "qutadghu-50-wisdom-curator",
        "author": "يۈسۈپ خاس ھاجىپ",
        "total": len(wisdoms_out),
        "categories": {
            "ethics": sum(1 for w in wisdoms_out if w["category"] == "ethics"),
            "statecraft": sum(1 for w in wisdoms_out if w["category"] == "statecraft"),
            "social": sum(1 for w in wisdoms_out if w["category"] == "social"),
        },
        "wisdoms": wisdoms_out,
    }

    os.makedirs(os.path.dirname(OUTPUT_JSON), exist_ok=True)
    minified = json.dumps(payload, ensure_ascii=False, separators=(",", ":"))
    assert "پەلسەپ" not in minified, "Forbidden philosophy term leaked into curated output!"
    Path(OUTPUT_JSON).write_text(minified, encoding="utf-8")

    print(f"Curated {len(wisdoms_out)} wisdoms from {len(seen_hashes)} unique source .md files.")
    print(f"Categories: {payload['categories']}")
    print(f"Output: {OUTPUT_JSON} ({len(minified.encode('utf-8')) / 1024:.1f} KB)")
    for w in wisdoms_out[:9]:
        print(f"  #{w['id']:02d} [{w['category']}] {w['title']} :: {w['text'][:70]}")


if __name__ == "__main__":
    curate_50()
