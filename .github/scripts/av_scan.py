#!/usr/bin/env python3
"""Scan a release artifact with Jotti's Malware Scan and publish Markdown report."""

from __future__ import annotations

import argparse
import hashlib
import html
import json
import os
import re
import subprocess
import sys
import tempfile
import time
from pathlib import Path
from urllib.parse import quote

BASE_URL = "https://virusscan.jotti.org"
MAX_FILE_SIZE = 262_144_000
START_MARKER = "<!-- AV_SCAN_START -->"
END_MARKER = "<!-- AV_SCAN_END -->"

ENGINE_NAMES = {
    "adaware": "Adaware",
    "agnitum": "Agnitum",
    "arcabit": "Arcabit",
    "avast": "Avast",
    "avg": "AVG",
    "avira": "Avira",
    "bitdefender": "BitDefender",
    "clamav": "ClamAV",
    "cyren": "Cyren",
    "drweb": "Dr. Web",
    "escan": "eScan",
    "eset": "ESET",
    "fortinet": "Fortinet",
    "fprot": "F-PROT",
    "fsecure": "F-Secure",
    "gdata": "G DATA",
    "ikarus": "Ikarus",
    "k7": "K7 AV",
    "kaspersky": "Kaspersky",
    "panda": "Panda",
    "quickheal": "Quick Heal",
    "sophos": "Sophos",
    "trendmicro": "Trend Micro",
    "vba32": "VBA32",
    "whitearmor": "WhiteArmor",
    "zxcore": "ZXCore",
}

TEXT = {
    "en": {
        "locale": "en-US",
        "badge_label": "Jotti AV",
        "badge_clean": "{clean}/{total} clean",
        "badge_decompression_bomb": "no malware ({clean}/{total} clean)",
        "badge_threat": "{threats}/{total} threats",
        "file_col": "File",
        "release_col": "Release",
        "result_col": "Result",
        "date_col": "Scan date",
        "sha256_col": "SHA-256",
        "report_col": "Report",
        "open_report": "Open Jotti report ↗",
        "result_clean": "Clean (`0/{checked}` threats)",
        "result_decompression_bomb": "No malware detected (`{clean}/{checked}` clean; Avast reported `decompression bomb` archive warning)",
        "result_threat": "**{threats}/{checked} threats detected**",
        "details_summary": "Detailed scan results ({total} antivirus engines)",
        "engine_col": "Engine",
        "sig_col": "Signatures",
        "verdict_col": "Verdict",
        "verdict_clean": "Clean",
        "verdict_unavailable": "Unsupported / unavailable (`{detail}`)",
        "verdict_warning": "Warning: `{detail}`",
        "verdict_threat": "**Threat: `{detail}`**",
    },
    "ru": {
        "locale": "ru-RU",
        "badge_label": "Jotti AV",
        "badge_clean": "0/{total} угроз",
        "badge_decompression_bomb": "вирусов нет ({clean}/{total})",
        "badge_threat": "{threats}/{total} угроз",
        "file_col": "Файл",
        "release_col": "Релиз",
        "result_col": "Результат",
        "date_col": "Дата проверки",
        "sha256_col": "SHA-256",
        "report_col": "Отчёт",
        "open_report": "Открыть отчёт на Jotti ↗",
        "result_clean": "Чисто (`0/{checked}` угроз)",
        "result_decompression_bomb": "Вирусов нет (`{clean}/{checked}` чисто; Avast выдал техническое предупреждение `decompression bomb` на сжатие архива)",
        "result_threat": "**Обнаружены угрозы: `{threats}/{checked}`**",
        "details_summary": "Подробные результаты ({total} антивирусов)",
        "engine_col": "Антивирус",
        "sig_col": "Базы",
        "verdict_col": "Вердикт",
        "verdict_clean": "Чисто",
        "verdict_unavailable": "Не поддерживается (`{detail}`)",
        "verdict_warning": "Предупреждение: `{detail}`",
        "verdict_threat": "**Угроза: `{detail}`**",
    },
}

FINISH_PATTERNS = (
    "Scan taken",
    "Scan finished",
    "found malware",
    "Проверка завершена",
    "обнаружили",
)


def compute_hashes(file_path: Path) -> dict[str, str | int]:
    md5 = hashlib.md5()
    sha1 = hashlib.sha1()
    sha256 = hashlib.sha256()
    size = 0
    with file_path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            size += len(chunk)
            md5.update(chunk)
            sha1.update(chunk)
            sha256.update(chunk)
    return {
        "size": size,
        "md5": md5.hexdigest().lower(),
        "sha1": sha1.hexdigest().lower(),
        "sha256": sha256.hexdigest().lower(),
    }


def run_curl(args: list[str], timeout: int = 60, retries: int = 3) -> str:
    last_err = ""
    for attempt in range(1, retries + 1):
        proc = subprocess.run(
            ["curl", "-sS", "--fail-with-body", "--max-time", str(timeout), *args],
            capture_output=True,
            text=True,
        )
        if proc.returncode == 0:
            return proc.stdout
        last_err = f"exit={proc.returncode} stderr={proc.stderr.strip()} body={proc.stdout[:240].strip()}"
        if attempt < retries:
            print(f"curl attempt {attempt}/{retries} failed: {last_err}", file=sys.stderr, flush=True)
            time.sleep(3 * attempt)
    raise RuntimeError(f"curl failed after {retries} attempts: {last_err}")


def strip_tags(raw: str) -> str:
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", raw))).strip()


def find_existing_job(sha256: str, locale: str) -> str | None:
    page = run_curl(["-L", f"{BASE_URL}/{locale}/search/hash/{sha256}"], timeout=30)
    match = re.search(r"filescanjob/([A-Za-z0-9]+)", page)
    if not match:
        match = re.search(r"statusText\[([A-Za-z0-9]+)\]", page)
    return match.group(1) if match else None


def upload_to_jotti(file_path: Path, locale: str) -> str:
    with tempfile.NamedTemporaryFile(prefix="jotti-cookies-", delete=False) as tmp:
        cookie_path = tmp.name
    try:
        run_curl(["-c", cookie_path, f"{BASE_URL}/{locale}/scan-file"], timeout=30)
        raw = run_curl(
            [
                "-b", cookie_path,
                "-c", cookie_path,
                "-H", "X-Requested-With: XMLHttpRequest",
                "-H", f"Referer: {BASE_URL}/{locale}/scan-file",
                "-F", f"MAX_FILE_SIZE={MAX_FILE_SIZE}",
                "-F", f"sample-file[]=@{file_path}",
                f"{BASE_URL}/{locale}/submit-file?isAjax=true",
            ],
            timeout=600,
        )
    finally:
        if os.path.exists(cookie_path):
            os.remove(cookie_path)

    try:
        data = json.loads(raw)
    except json.JSONDecodeError as exc:
        raise RuntimeError(f"Unexpected non-JSON upload response from Jotti: {raw[:400]}") from exc
    redirect = str(data.get("redirecturl") or "")
    match = re.search(r"filescanjob/([A-Za-z0-9]+)", redirect)
    if not match:
        raise RuntimeError(f"Missing job ID in Jotti upload response: {raw[:400]}")
    return match.group(1)


def wait_for_scan(job_id: str, locale: str, max_wait: int = 300) -> dict:
    deadline = time.time() + max_wait
    last_line = ""
    while time.time() < deadline:
        raw = run_curl(
            [f"{BASE_URL}/ajax/filescanjobprogress.php?id={job_id}&lang={locale}"],
            timeout=30,
        )
        try:
            data = json.loads(raw)
        except json.JSONDecodeError:
            print(f"Non-JSON poll response for {job_id}: {raw[:200]}", file=sys.stderr, flush=True)
            time.sleep(5)
            continue
        meta = data.get("meta") or {}
        status = str(meta.get("statustext") or "")
        finishstamp = str(meta.get("finishstamp") or "").strip()
        scanners = data.get("filescanner") or {}
        count = len(scanners) if isinstance(scanners, dict) else 0
        line = f"job={job_id} scanners={count} finish={bool(finishstamp)} status={status}"
        if line != last_line:
            print(line, flush=True)
            last_line = line
        if finishstamp or any(token in status for token in FINISH_PATTERNS):
            return meta
        time.sleep(5)
    raise RuntimeError(f"Timed out waiting for Jotti scan job {job_id} after {max_wait}s")


def parse_report(page: str, job_id: str, meta: dict) -> dict:
    sig_dates: dict[str, str] = {}
    pat_sig = (
        r'id="sigFileDate\[' + re.escape(job_id) + r'\]\[([^\]]+)\]"[^>]*>(.*?)</div>'
    )
    for m in re.finditer(pat_sig, page, re.S):
        sig_dates[m.group(1)] = strip_tags(m.group(2))

    engines: list[dict[str, str]] = []
    pat_res = (
        r'class="stack-horizontally filescannerresult ([^"]+)"\s+'
        r'id="detection\[' + re.escape(job_id) + r'\]\[([^\]]+)\]"[^>]*>(.*?)</div>'
    )
    for m in re.finditer(pat_res, page, re.S):
        css_cls = m.group(1).strip()
        eng_id = m.group(2).strip()
        detail = strip_tags(m.group(3))
        if "result-clean" in css_cls:
            kind = "clean"
        elif "result-unavailable" in css_cls:
            kind = "unavailable"
        elif eng_id.lower() == "avast" and "decompression bomb" in detail.lower():
            kind = "decompression_bomb"
        elif "result-infected" in css_cls:
            kind = "threat"
        else:
            kind = "threat" if detail else "clean"
        engines.append(
            {
                "id": eng_id,
                "name": ENGINE_NAMES.get(eng_id.lower(), eng_id),
                "sig_date": sig_dates.get(eng_id, "—"),
                "css": css_cls,
                "detail": detail,
                "kind": kind,
            }
        )

    pat_date = r'id="scanTakenOn\[' + re.escape(job_id) + r'\]"[^>]*>(.*?)</td>'
    m_date = re.search(pat_date, page, re.S)
    scan_date = strip_tags(m_date.group(1)) if m_date else str(meta.get("finishstamp") or meta.get("startstamp") or "—")

    return {
        "scan_date": scan_date or "—",
        "engines": engines,
    }


def render_markdown(
    lang: str,
    file_name: str,
    tag: str,
    hashes: dict[str, str | int],
    report_url: str,
    scan_date: str,
    engines: list[dict[str, str]],
) -> tuple[str, int]:
    t = TEXT[lang]
    total = len(engines)
    clean_count = sum(1 for e in engines if e["kind"] == "clean")
    unavailable_count = sum(1 for e in engines if e["kind"] == "unavailable")
    checked = total - unavailable_count
    bomb_count = sum(1 for e in engines if e["kind"] == "decompression_bomb")
    threat_count = sum(1 for e in engines if e["kind"] == "threat")

    if threat_count > 0:
        color = "red"
        badge_msg = t["badge_threat"].format(threats=threat_count, total=checked)
        result_text = t["result_threat"].format(threats=threat_count, checked=checked)
    elif bomb_count > 0:
        color = "brightgreen"
        badge_msg = t["badge_decompression_bomb"].format(clean=clean_count, total=checked)
        result_text = t["result_decompression_bomb"].format(clean=clean_count, checked=checked)
    else:
        color = "brightgreen"
        badge_msg = t["badge_clean"].format(clean=clean_count, total=checked)
        result_text = t["result_clean"].format(checked=checked)

    badge_url = (
        f"https://img.shields.io/badge/"
        f"{quote(t['badge_label'], safe='')}-{quote(badge_msg, safe='')}-{color}?style=flat-square"
    )

    lines = [
        START_MARKER,
        f"[![{t['badge_label']}: {badge_msg}]({badge_url})]({report_url})",
        "",
        f"| {t['file_col']} | {t['release_col']} | {t['result_col']} | {t['date_col']} | {t['sha256_col']} | {t['report_col']} |",
        "|---|---|---|---|---|---|",
        (
            f"| `{file_name}` | `{tag}` | {result_text} | {scan_date} | "
            f"`{hashes['sha256']}` | [{t['open_report']}]({report_url}) |"
        ),
        "",
        "<details>",
        f"<summary>{t['details_summary'].format(total=total)}</summary>",
        "",
        f"| {t['engine_col']} | {t['sig_col']} | {t['verdict_col']} |",
        "|---|---|---|",
    ]
    for e in engines:
        if e["kind"] == "clean":
            verdict = t["verdict_clean"]
        elif e["kind"] == "unavailable":
            verdict = t["verdict_unavailable"].format(detail=e["detail"] or e["css"])
        elif e["kind"] == "decompression_bomb":
            verdict = t["verdict_warning"].format(detail=e["detail"])
        else:
            verdict = t["verdict_threat"].format(detail=e["detail"] or e["css"])
        lines.append(f"| {e['name']} | {e['sig_date']} | {verdict} |")

    lines.extend(["", "</details>", END_MARKER])
    return "\n".join(lines), threat_count


def replace_markers(path: Path, block: str) -> None:
    content = path.read_text(encoding="utf-8")
    pattern = re.compile(re.escape(START_MARKER) + r".*?" + re.escape(END_MARKER), re.S)
    if not pattern.search(content):
        raise RuntimeError(f"Markers {START_MARKER} / {END_MARKER} not found in {path}")
    updated = pattern.sub(lambda _: block, content, count=1)
    path.write_text(updated, encoding="utf-8")


def main() -> int:
    parser = argparse.ArgumentParser(description="Scan a file on Jotti and publish Markdown results.")
    parser.add_argument("--file", required=True, type=Path, help="Path to artifact to scan")
    parser.add_argument("--tag", required=True, help="Release tag (e.g. v1.2.3)")
    parser.add_argument("--readme", required=True, type=Path, help="README.md path with AV_SCAN markers")
    parser.add_argument("--release-notes-out", required=True, type=Path, help="Output file for release notes block")
    parser.add_argument("--lang", choices=("en", "ru"), default="en", help="Report language")
    parser.add_argument("--max-wait", type=int, default=300, help="Max wait seconds for Jotti scan")
    parser.add_argument("--job-id", default="", help="Optional existing Jotti job ID to poll instead of uploading")
    args = parser.parse_args()

    file_path = args.file.resolve()
    if not file_path.is_file():
        raise FileNotFoundError(f"File not found: {file_path}")

    hashes = compute_hashes(file_path)
    if int(hashes["size"]) > MAX_FILE_SIZE:
        raise RuntimeError(f"File exceeds Jotti 250 MB limit: {hashes['size']} bytes")

    locale = TEXT[args.lang]["locale"]
    print(f"Scanning {file_path.name} ({hashes['size']} bytes, sha256={hashes['sha256']}) via {locale}", flush=True)

    job_id = args.job_id.strip() or find_existing_job(str(hashes["sha256"]), locale)
    if job_id:
        print(f"Reusing existing Jotti job: {job_id}", flush=True)
    else:
        job_id = upload_to_jotti(file_path, locale)
        print(f"Uploaded to Jotti job: {job_id}", flush=True)

    report_url = f"{BASE_URL}/{locale}/filescanjob/{job_id}"
    # Jotti does not start scanning until the report page is loaded at least once.
    run_curl([report_url], timeout=30)

    meta = wait_for_scan(job_id, locale, max_wait=args.max_wait)
    page = run_curl([report_url], timeout=30)

    page_lower = page.lower()
    if str(hashes["md5"]) not in page_lower or str(hashes["sha1"]) not in page_lower:
        raise RuntimeError(
            f"Hash mismatch on Jotti report {report_url}: expected md5={hashes['md5']} sha1={hashes['sha1']}"
        )

    parsed = parse_report(page, job_id, meta)
    if not parsed["engines"]:
        raise RuntimeError(f"No antivirus engine results parsed from {report_url}")

    block, threat_count = render_markdown(
        lang=args.lang,
        file_name=file_path.name,
        tag=args.tag,
        hashes=hashes,
        report_url=report_url,
        scan_date=parsed["scan_date"],
        engines=parsed["engines"],
    )

    replace_markers(args.readme, block)
    args.release_notes_out.parent.mkdir(parents=True, exist_ok=True)
    args.release_notes_out.write_text(block + "\n", encoding="utf-8")

    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        with open(summary_path, "a", encoding="utf-8") as sf:
            sf.write(block + "\n\n")

    print(f"Published report: {report_url} ({len(parsed['engines'])} engines, threats={threat_count})", flush=True)
    return 2 if threat_count > 0 else 0


if __name__ == "__main__":
    sys.exit(main())
