
import pandas as pd
import joblib

from pathlib import Path
from sklearn.metrics import (
    accuracy_score,
    precision_score,
    recall_score,
    f1_score,
    classification_report,
    confusion_matrix
)

MODEL_PATH = Path("models/scam_detector.joblib")
THRESHOLD_PATH = Path("models/scam_threshold.txt")
TEST_PATH = Path("dataset/cleaned/test.csv")

model = joblib.load(MODEL_PATH)
threshold = float(THRESHOLD_PATH.read_text().strip())

df = pd.read_csv(TEST_PATH)

X = df["text"].fillna("").astype(str)
y = df["is_scam"].astype(int)

scores = model.decision_function(X)
predictions = (scores >= threshold).astype(int)

tn, fp, fn, tp = confusion_matrix(
    y, predictions, labels=[0, 1]
).ravel()

print("\nFINAL TEST RESULTS")
print("=" * 45)

print("Threshold:", threshold)
print("Total messages:", len(y))
print("Accuracy:", round(accuracy_score(y, predictions), 4))
print("Scam precision:", round(
    precision_score(y, predictions), 4
))
print("Scam recall:", round(
    recall_score(y, predictions), 4
))
print("Scam F1-score:", round(
    f1_score(y, predictions), 4
))

print("\nCONFUSION MATRIX")
print(confusion_matrix(y, predictions, labels=[0, 1]))

print("\nCONFUSION MATRIX BREAKDOWN")
print("True negatives:", tn)
print("False positives:", fp)
print("False negatives:", fn)
print("True positives:", tp)

print("\nFALSE POSITIVE RATE:", round(fp / (fp + tn), 4))
print("FALSE NEGATIVE RATE:", round(fn / (fn + tp), 4))

print("\nCLASSIFICATION REPORT")
print(classification_report(
    y,
    predictions,
    labels=[0, 1],
    target_names=["legitimate", "scam"],
    zero_division=0
))

print("\nLANGUAGE-WISE TEST PERFORMANCE")

for language in sorted(df["language"].dropna().unique()):
    mask = df["language"] == language

    language_true = y[mask]
    language_pred = predictions[mask]

    print(f"\n{language}")
    print("Messages:", len(language_true))

    print(classification_report(
        language_true,
        language_pred,
        labels=[0, 1],
        target_names=["legitimate", "scam"],
        zero_division=0
    ))

print("\nFINAL EVALUATION COMPLETED")
