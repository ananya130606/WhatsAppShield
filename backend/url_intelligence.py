
import json
import os
import re
import time
from threading import Lock
from urllib.error import HTTPError, URLError
from urllib.parse import urlparse
from urllib.request import Request, urlopen

API_URL = "https://safebrowsing.googleapis.com/v4/threatMatches:find"
MAX_URLS = 5
REQUEST_TIMEOUT = 8
DEFAULT_CACHE_SECONDS = 300
MAX_CACHE_ENTRIES = 5000

URL_PATTERN = re.compile(
    r"(?i)\b(?:https?://|www\.)[^\s<>\"']+"
)

CACHE = {}
CACHE_LOCK = Lock()


def extract_urls(text: str) -> list[str]:
    extracted = []
    seen = set()

    for match in URL_PATTERN.findall(text):
        url = match.rstrip(".,!?;:)]}\"'")

        if url.lower().startswith("www."):
            url = "https://" + url

        parsed = urlparse(url)

        if parsed.scheme not in ("http", "https"):
            continue

        if not parsed.hostname:
            continue

        if parsed.username or parsed.password:
            continue

        normalized = url.strip()

        key = normalized.lower()

        if key not in seen:
            seen.add(key)
            extracted.append(normalized)

        if len(extracted) >= MAX_URLS:
            break

    return extracted


def get_cache_entry(url: str):
    now = time.monotonic()

    with CACHE_LOCK:
        entry = CACHE.get(url)

        if not entry:
            return None

        verdict, threat_types, expires_at = entry

        if now >= expires_at:
            CACHE.pop(url, None)
            return None

        return verdict, threat_types


def save_cache_entry(
    url: str,
    verdict: str,
    threat_types: list[str],
    ttl: int
):
    now = time.monotonic()

    with CACHE_LOCK:
        if len(CACHE) >= MAX_CACHE_ENTRIES:
            expired = [
                key for key, value in CACHE.items()
                if now >= value[2]
            ]

            for key in expired:
                CACHE.pop(key, None)

            if len(CACHE) >= MAX_CACHE_ENTRIES:
                oldest_key = min(
                    CACHE,
                    key=lambda key: CACHE[key][2]
                )
                CACHE.pop(oldest_key, None)

        CACHE[url] = (
            verdict,
            threat_types,
            now + max(1, ttl)
        )


def parse_cache_duration(value) -> int:
    if not isinstance(value, str):
        return DEFAULT_CACHE_SECONDS

    match = re.fullmatch(r"(\d+(?:\.\d+)?)s", value.strip())

    if not match:
        return DEFAULT_CACHE_SECONDS

    return max(1, int(float(match.group(1))))


def check_urls(urls: list[str]) -> list[dict]:
    if not urls:
        return []

    api_key = os.getenv("GOOGLE_SAFE_BROWSING_API_KEY")

    if not api_key:
        return [
            {
                "url": url,
                "domain": urlparse(url).hostname or "",
                "verdict": "UNAVAILABLE",
                "google_safe_browsing": "UNAVAILABLE",
                "threat_types": []
            }
            for url in urls
        ]

    results = {}
    uncached_urls = []

    for url in urls:
        cached = get_cache_entry(url)

        if cached:
            verdict, threat_types = cached
            results[url] = (verdict, threat_types)
        else:
            uncached_urls.append(url)

    if uncached_urls:
        payload = {
            "client": {
                "clientId": "whatsapp-shield",
                "clientVersion": "2.0"
            },
            "threatInfo": {
                "threatTypes": [
                    "MALWARE",
                    "SOCIAL_ENGINEERING",
                    "UNWANTED_SOFTWARE",
                    "POTENTIALLY_HARMFUL_APPLICATION"
                ],
                "platformTypes": [
                    "ANY_PLATFORM"
                ],
                "threatEntryTypes": [
                    "URL"
                ],
                "threatEntries": [
                    {"url": url}
                    for url in uncached_urls
                ]
            }
        }

        request_url = f"{API_URL}?key={api_key}"

        request = Request(
            request_url,
            data=json.dumps(payload).encode("utf-8"),
            headers={
                "Content-Type": "application/json"
            },
            method="POST"
        )

        try:
            with urlopen(request, timeout=REQUEST_TIMEOUT) as response:
                data = json.loads(response.read().decode("utf-8"))

            matches = data.get("matches", [])
            ttl = parse_cache_duration(data.get("cacheDuration"))

            matched_urls = {}

            for item in matches:
                threat = item.get("threat", {})
                matched_url = threat.get("url")

                if matched_url:
                    matched_urls.setdefault(
                        matched_url.lower(),
                        []
                    ).append(item.get("threatType", "UNKNOWN"))

            for url in uncached_urls:
                threat_types = matched_urls.get(url.lower(), [])

                if threat_types:
                    verdict = "MALICIOUS"
                else:
                    verdict = "NO_KNOWN_THREAT"

                results[url] = (verdict, threat_types)

                save_cache_entry(
                    url,
                    verdict,
                    threat_types,
                    ttl
                )

        except (HTTPError, URLError, TimeoutError, OSError, ValueError):
            for url in uncached_urls:
                results[url] = ("UNAVAILABLE", [])

    output = []

    for url in urls:
        verdict, threat_types = results.get(
            url,
            ("UNAVAILABLE", [])
        )

        output.append({
            "url": url,
            "domain": urlparse(url).hostname or "",
            "verdict": verdict,
            "google_safe_browsing": verdict,
            "threat_types": threat_types
        })

    return output


def verify_message_urls(text: str) -> dict:
    urls = extract_urls(text)

    if not urls:
        return {
            "url_verdict": "NOT_CHECKED",
            "url_checks": []
        }

    checks = check_urls(urls)

    verdicts = [
        item["verdict"]
        for item in checks
    ]

    if "MALICIOUS" in verdicts:
        overall_verdict = "MALICIOUS"
    elif all(v == "NO_KNOWN_THREAT" for v in verdicts):
        overall_verdict = "NO_KNOWN_THREAT"
    else:
        overall_verdict = "UNAVAILABLE"

    return {
        "url_verdict": overall_verdict,
        "url_checks": checks
    }
