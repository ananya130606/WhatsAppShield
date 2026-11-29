
import pandas as pd
import joblib

from pathlib import Path
from sklearn.metrics import confusion_matrix

DATA_DIR = Path("dataset/cleaned")
MODEL_PATH = Path("models/scam_detector.joblib")
THRESHOLD_PATH = Path("models/scam_threshold.txt")

model = joblib.load(MODEL_PATH)
threshold = float(THRESHOLD_PATH.read_text().strip())

df = pd.read_csv(DATA_DIR / "validation.csv")
df["text"] = df["text"].fillna("").astype(str)
df["is_scam"] = df["is_scam"].astype(int)

X = df["text"]
y = df["is_scam"]

scores = model.decision_function(X)
predictions = (scores >= threshold).astype(int)

df["decision_score"] = scores
df["prediction"] = predictions

false_positives = df[
    (df["is_scam"] == 0) &
    (df["prediction"] == 1)
].copy()

print("\n" + "=" * 65)
print("FALSE POSITIVE ANALYSIS")
print("=" * 65)

print("\nTotal false positives:", len(false_positives))

print("\nFalse positives by language:")
print(
    false_positives.groupby("language").size()
    .sort_values(ascending=False)
    .to_string()
)

print("\nFalse positive rate by language:")

for language, group in df[df["is_scam"] == 0].groupby("language"):
    flagged = (group["prediction"] == 1).sum()
    total = len(group)
    rate = flagged / total * 100 if total else 0

    print(
        f"{language}: {flagged}/{total} "
        f"({rate:.2f}%)"
    )

print("\n" + "=" * 65)
print("TOP 20 FALSE POSITIVES")
print("=" * 65)

false_positives = false_positives.sort_values(
    "decision_score",
    ascending=False
)

for index, (_, row) in enumerate(
    false_positives.head(20).iterrows(), 1
):
    print(f"\n{index}. Language: {row['language']}")
    print(f"Decision score: {row['decision_score']:.6f}")
    print(f"Message: {row['text'][:500]}")

print("\n" + "=" * 65)
print("CONFUSION MATRIX")
print("=" * 65)

print(confusion_matrix(y, predictions, labels=[0, 1]))

print("\nAnalysis completed.")
