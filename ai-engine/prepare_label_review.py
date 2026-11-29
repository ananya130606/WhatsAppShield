
import pandas as pd
from pathlib import Path

DATA_DIR = Path("dataset/cleaned")
INPUT_FILE = DATA_DIR / "false_positives_audit.csv"
OUTPUT_FILE = DATA_DIR / "false_positives_review.csv"

if not INPUT_FILE.exists():
    print("False positives audit file not found.")
    raise SystemExit

df = pd.read_csv(INPUT_FILE)

review = df[[
    "text",
    "language",
    "decision_score",
    "actual_class",
    "predicted_class"
]].copy()

review["correct_label"] = ""
review["review_notes"] = ""

review.to_csv(OUTPUT_FILE, index=False)

print("Label review file created successfully.")
print("Total messages to review:", len(review))
print("Saved at:", OUTPUT_FILE)
print("\nOpen this file in Excel.")
print("Fill correct_label with:")
print("0 = Legitimate")
print("1 = Scam")
print("Leave uncertain messages blank.")
