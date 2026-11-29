
import pandas as pd
import joblib

from pathlib import Path
from sklearn.metrics import (
    precision_recall_curve,
    precision_score,
    recall_score,
    f1_score,
    confusion_matrix
)

DATA_DIR = Path("dataset/cleaned")
MODEL_PATH = Path("models/scam_detector.joblib")
OUTPUT_PATH = Path("models/scam_threshold.txt")

model = joblib.load(MODEL_PATH)

df = pd.read_csv(DATA_DIR / "validation.csv")

X = df["text"].fillna("").astype(str)
y = df["is_scam"].astype(int)

scores = model.decision_function(X)

precisions, recalls, thresholds = precision_recall_curve(y, scores)

target_recall = 0.98

eligible = [
    i for i in range(len(thresholds))
    if recalls[i] >= target_recall
]

if not eligible:
    print("No threshold achieves the target recall.")
    print("Try a lower target or review the model.")
else:
    best_index = max(
        eligible,
        key=lambda i: precisions[i]
    )

    best_threshold = thresholds[best_index]

    predictions = (scores >= best_threshold).astype(int)

    print("\nTUNED THRESHOLD RESULTS")
    print("Threshold:", best_threshold)
    print("Precision:", precision_score(y, predictions))
    print("Recall:", recall_score(y, predictions))
    print("F1-score:", f1_score(y, predictions))
    print("\nConfusion Matrix:")
    print(confusion_matrix(y, predictions, labels=[0, 1]))

    OUTPUT_PATH.write_text(str(best_threshold))

    print("\nThreshold saved successfully.")
