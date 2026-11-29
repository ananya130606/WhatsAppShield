
from fastapi import FastAPI, HTTPException, Request, Depends
from pydantic import BaseModel, Field
from pathlib import Path
from collections import defaultdict, deque
from threading import Lock
from time import monotonic
import joblib
import re

from backend.url_intelligence import verify_message_urls

app = FastAPI(
    title="WhatsApp Shield API",
    version="2.0.0"
)

ROOT_DIR = Path(__file__).resolve().parent.parent
MODEL_DIR = ROOT_DIR / "ai-engine" / "models"

MODEL_PATH = MODEL_DIR / "scam_detector.joblib"
THRESHOLD_PATH = MODEL_DIR / "scam_threshold.txt"

model = joblib.load(MODEL_PATH)
threshold = float(THRESHOLD_PATH.read_text().strip())

RATE_LIMIT = 30
RATE_WINDOW = 60
MAX_TRACKED_CLIENTS = 10000

request_history = defaultdict(deque)
rate_limit_lock = Lock()


class MessageRequest(BaseModel):
    text: str = Field(min_length=1, max_length=10000)


class UrlCheckResult(BaseModel):
    url: str
    domain: str
    verdict: str
    google_safe_browsing: str
    threat_types: list[str]


class PredictionResponse(BaseModel):
    classification: str
    is_scam: bool
    decision_score: float
    recommendation: str
    threat_category: str
    url_verdict: str
    url_checks: list[UrlCheckResult]


def get_client_ip(request: Request) -> str:
    cloudflare_ip = request.headers.get("cf-connecting-ip")

    if cloudflare_ip:
        return cloudflare_ip.strip()

    if request.client:
        return request.client.host

    return "unknown"


def enforce_rate_limit(request: Request):
    client_ip = get_client_ip(request)
    now = monotonic()

    with rate_limit_lock:
        timestamps = request_history[client_ip]

        while timestamps and now - timestamps[0] >= RATE_WINDOW:
            timestamps.popleft()

        if len(timestamps) >= RATE_LIMIT:
            raise HTTPException(
                status_code=429,
                detail="Rate limit exceeded. Please try again later."
            )

        timestamps.append(now)

        if len(request_history) > MAX_TRACKED_CLIENTS:
            expired_clients = [
                ip for ip, history in request_history.items()
                if not history or now - history[-1] >= RATE_WINDOW
            ]

            for ip in expired_clients:
                request_history.pop(ip, None)


def classify_threat(text: str) -> str:
    text = text.lower()

    patterns = {
        "OTP and Verification Scam": [
            r"\botp\b",
            r"one time password",
            r"verification code",
            r"security code",
            r"share.*code",
            r"send.*otp",
            r"\b\d{4,8}\s*(?:digit|digits)?\s*(?:code|otp)\b"
        ],
        "Financial Fraud and Payment Scam": [
            r"\bupi\b",
            r"\bbank account\b",
            r"\bcredit card\b",
            r"\bdebit card\b",
            r"\brefund\b",
            r"\bpayment\b",
            r"\btransaction\b",
            r"\bk(yc|now your customer)\b",
            r"\baccount blocked\b",
            r"\baccount suspended\b",
            r"\bprocessing fee\b"
        ],
        "Impersonation and Identity Fraud": [
            r"\bpolice officer\b",
            r"\bcbi\b",
            r"\bcustoms officer\b",
            r"\bbank official\b",
            r"\bcustomer support\b",
            r"\bgovernment official\b",
            r"\bpretending to be\b",
            r"\bthis is your (?:son|daughter|brother|sister|friend)\b"
        ],
        "Phishing and Credential Theft": [
            r"\bpassword\b",
            r"\blogin\b",
            r"\bsign in\b",
            r"\bcredentials\b",
            r"\bverify your account\b",
            r"\bupdate your account\b",
            r"\breset your password\b",
            r"\baccount verification\b"
        ],
        "Prize, Lottery and Job Scam": [
            r"\blottery\b",
            r"\blucky draw\b",
            r"\bprize money\b",
            r"\byou have won\b",
            r"\byou are a winner\b",
            r"\bclaim your prize\b",
            r"\bjob offer\b",
            r"\bwork from home\b",
            r"\bregistration fee\b",
            r"\bselected for a job\b"
        ],
        "Suspicious Links": [
            r"https?://",
            r"\bwww\.",
            r"\bbit\.ly\b",
            r"\btinyurl\b",
            r"\bclick here\b",
            r"\bopen this link\b"
        ]
    }

    for category, expressions in patterns.items():
        if any(re.search(pattern, text) for pattern in expressions):
            return category

    return "Other / Unclassified Threat"


@app.get("/")
def home():
    return {
        "message": "WhatsApp Shield API is running"
    }


@app.get("/health")
def health():
    return {
        "status": "healthy",
        "model": "Linear SVM",
        "threat_intelligence": "Google Safe Browsing"
    }


@app.post(
    "/predict",
    response_model=PredictionResponse,
    dependencies=[Depends(enforce_rate_limit)]
)
def predict_message(request: MessageRequest):
    text = request.text.strip()

    if not text:
        raise HTTPException(
            status_code=400,
            detail="Message cannot be empty"
        )

    score = float(model.decision_function([text])[0])
    is_scam = score >= threshold

    if is_scam:
        classification = "SCAM"
        recommendation = (
            "Do not click links or share personal information. "
            "Verify the sender independently."
        )
        threat_category = classify_threat(text)
    else:
        classification = "NO SCAM DETECTED"
        recommendation = (
            "The model did not identify scam indicators. "
            "Always remain cautious."
        )
        threat_category = "NONE"

    url_results = verify_message_urls(text)

    return PredictionResponse(
        classification=classification,
        is_scam=is_scam,
        decision_score=round(score, 6),
        recommendation=recommendation,
        threat_category=threat_category,
        url_verdict=url_results["url_verdict"],
        url_checks=url_results["url_checks"]
    )
