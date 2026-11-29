
import pandas as pd
import joblib

from pathlib import Path

DATA_DIR = Path("dataset/cleaned")
MODEL_PATH = Path("models/scam_detector.joblib")
THRESHOLD_PATH = Path("models/scam_threshold.txt")

model = joblib.load(MODEL_PATH)
threshold = float(THRESHOLD_PATH.read_text().strip())

df = pd.read_csv(DATA_DIR / "validation.csv")
df["text"] = df["text"].fillna("").astype(str)
df["is_scam"] = df["is_scam"].astype(int)

scores = model.decision_function(df["text"])
df["decision_score"] = scores
df["predicted_label"] = (scores >= threshold).astype(int)

df["predicted_class"] = df["predicted_label"].map({
    0: "Legitimate",
    1: "Scam"
})

df["actual_class"] = df["is_scam"].map({
    0: "Legitimate",
    1: "Scam"
})

false_positives = df[
    (df["is_scam"] == 0) &
    (df["predicted_label"] == 1)
].copy()

false_negatives = df[
    (df["is_scam"] == 1) &
    (df["predicted_label"] == 0)
].copy()

false_positives.to_csv(
    DATA_DIR / "false_positives_audit.csv",
    index=False
)

false_negatives.to_csv(
    DATA_DIR / "false_negatives_audit.csv",
    index=False
)

print("Audit files created successfully.")
print("False positives:", len(false_positives))
print("False negatives:", len(false_negatives))
print("Files saved inside:", DATA_DIR)
