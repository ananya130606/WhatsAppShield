
import pandas as pd
import joblib
import shutil
import os

from pathlib import Path
from datetime import datetime
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline, FeatureUnion
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.svm import LinearSVC
from sklearn.metrics import (
    accuracy_score,
    precision_score,
    recall_score,
    f1_score,
    precision_recall_curve,
    classification_report,
    confusion_matrix
)

BASE_DIR = Path(__file__).resolve().parent
DATA_DIR = BASE_DIR / "dataset" / "cleaned"
MODEL_DIR = BASE_DIR / "models"

TRAIN_PATH = DATA_DIR / "train.csv"
VALIDATION_PATH = DATA_DIR / "validation.csv"
MODEL_PATH = MODEL_DIR / "scam_detector.joblib"
THRESHOLD_PATH = MODEL_DIR / "scam_threshold.txt"

TARGET_RECALL = 0.97
RANDOM_STATE = 42

legitimate_examples = [
    "Dear Customer, your monthly account statement is now available. Please log in through your bank's official mobile application to view it.",
    "Your account statement for October is ready. Open your usual banking application and select Statements to view it.",
    "Your salary has been credited to your bank account successfully.",
    "Your UPI payment was successful. Your transaction reference number is available in your banking application.",
    "Your fixed deposit receipt is available in your mobile banking application.",
    "Your cheque has been cleared and the amount has been credited to your account.",
    "Your scheduled loan EMI was successfully debited from your account.",
    "Your savings account interest has been credited for this quarter.",
    "Your debit card request has been received. You can check its status through your bank's official application.",
    "Thank you for updating your contact details at your bank branch.",
    "The scheduled maintenance of our banking application is complete. Banking services are now available.",
    "Your ATM cash withdrawal was successful.",
    "Your UPI payment mandate has been successfully cancelled.",
    "Your account balance has been updated following your recent deposit.",
    "Your bank statement is ready for download through the mobile application.",
    "Your card payment was successful. Thank you for using your debit card.",
    "Your bank branch will remain closed on Sunday. Digital banking services remain available.",
    "Your account has been credited with the amount transferred to you.",
    "Your debit card ending in 1234 was used for a purchase. If this was you, no action is required.",
    "Your request for a new cheque book has been registered.",
    "Your bank application has been updated successfully.",
    "Your monthly account summary is available in the banking application.",
    "Your account nomination details were successfully updated at the branch.",
    "Your bank has received your request for an account balance certificate.",
    "Your recent cash deposit has been credited to your account.",
    "Your mobile banking registration was completed successfully at the branch.",
    "Your debit card annual fee has been charged to your account.",
    "Your transaction history is available in your bank's official mobile application.",
    "Your request to update your registered email address has been processed.",
    "Your bank will never ask you to share your PIN or OTP over a phone call."
]

scam_examples = [
    "Your bank account will be blocked today. Verify your ATM PIN immediately using this link.",
    "Your KYC has expired. Send your OTP to prevent your bank account from being suspended.",
    "Congratulations! You have been approved for an instant loan. Pay a refundable processing fee to receive the money.",
    "Your debit card has been frozen. Click this link immediately to restore access.",
    "Your bank account has won a cash prize. Pay a small verification fee to claim your reward.",
    "Unusual login detected. Enter your banking password and card details to secure your account.",
    "Your UPI refund is pending. Enter your UPI PIN to receive the refund.",
    "Your loan disbursement is ready. Pay the verification charge immediately to release the funds.",
    "Your account will be permanently closed unless you confirm your ATM PIN through this link.",
    "Bank security alert: install this attached APK to protect your account.",
    "Your bank account is under investigation. Share your OTP with our verification officer.",
    "You have been selected for a guaranteed loan. Pay the advance fee to receive instant approval.",
    "Your account will be blocked within one hour. Verify your card details at this shortened link.",
    "Your debit card has been selected for a cash reward. Submit your CVV and OTP to claim it.",
    "Your bank KYC is incomplete. Click this link and enter your password to avoid account closure."
]

def make_features():
    return FeatureUnion([
        (
            "word",
            TfidfVectorizer(
                analyzer="word",
                ngram_range=(1, 2),
                max_features=100000,
                sublinear_tf=True
            )
        ),
        (
            "character",
            TfidfVectorizer(
                analyzer="char_wb",
                ngram_range=(3, 5),
                max_features=100000,
                sublinear_tf=True
            )
        )
    ])

def get_best_threshold(y_true, scores):
    precisions, recalls, thresholds = precision_recall_curve(
        y_true,
        scores
    )

    eligible = [
        i for i in range(len(thresholds))
        if recalls[i] >= TARGET_RECALL
    ]

    if not eligible:
        return None

    best_index = max(
        eligible,
        key=lambda i: (
            precisions[i],
            2 * precisions[i] * recalls[i] /
            (precisions[i] + recalls[i] + 1e-12)
        )
    )

    return thresholds[best_index]

def show_metrics(title, y_true, predictions):
    print("\n" + "=" * 60)
    print(title)
    print("=" * 60)

    print("Accuracy:", round(accuracy_score(y_true, predictions), 4))
    print("Scam Precision:", round(
        precision_score(y_true, predictions, zero_division=0), 4
    ))
    print("Scam Recall:", round(
        recall_score(y_true, predictions, zero_division=0), 4
    ))
    print("Scam F1-score:", round(
        f1_score(y_true, predictions, zero_division=0), 4
    ))

    print("\nClassification Report:")
    print(classification_report(
        y_true,
        predictions,
        labels=[0, 1],
        target_names=["Legitimate", "Scam"],
        zero_division=0
    ))

    print("Confusion Matrix:")
    print(confusion_matrix(y_true, predictions, labels=[0, 1]))

print("Loading datasets...")

if not TRAIN_PATH.exists() or not VALIDATION_PATH.exists():
    raise FileNotFoundError("Training or validation dataset not found.")

train_df = pd.read_csv(TRAIN_PATH)
validation_df = pd.read_csv(VALIDATION_PATH)

train_df["text"] = train_df["text"].fillna("").astype(str)
train_df["is_scam"] = train_df["is_scam"].astype(int)

validation_df["text"] = validation_df["text"].fillna("").astype(str)
validation_df["is_scam"] = validation_df["is_scam"].astype(int)

print("Original training messages:", len(train_df))
print("Validation messages:", len(validation_df))

fit_df, calibration_df = train_test_split(
    train_df,
    test_size=0.20,
    random_state=RANDOM_STATE,
    stratify=train_df["is_scam"]
)

supplemental = pd.DataFrame({
    "text": legitimate_examples + scam_examples,
    "is_scam": (
        [0] * len(legitimate_examples) +
        [1] * len(scam_examples)
    ),
    "language": ["English"] * (
        len(legitimate_examples) + len(scam_examples)
    )
})

fit_df = pd.concat(
    [fit_df, supplemental],
    ignore_index=True
)

X_fit = fit_df["text"]
y_fit = fit_df["is_scam"]

X_calibration = calibration_df["text"]
y_calibration = calibration_df["is_scam"]

X_validation = validation_df["text"]
y_validation = validation_df["is_scam"]

print("\nTraining messages:", len(fit_df))
print("Calibration messages:", len(calibration_df))
print("Additional synthetic examples:", len(supplemental))

candidates = {}

for class_weight in [None, "balanced"]:
    model_name = (
        "Linear SVM - Unbalanced"
        if class_weight is None
        else "Linear SVM - Balanced"
    )

    print("\n" + "=" * 60)
    print("TRAINING:", model_name)
    print("=" * 60)

    pipeline = Pipeline([
        ("features", make_features()),
        ("classifier", LinearSVC(
            class_weight=class_weight,
            max_iter=5000,
            random_state=RANDOM_STATE
        ))
    ])

    pipeline.fit(X_fit, y_fit)

    calibration_scores = pipeline.decision_function(X_calibration)

    threshold = get_best_threshold(
        y_calibration,
        calibration_scores
    )

    if threshold is None:
        print("Could not achieve target recall.")
        continue

    calibration_predictions = (
        calibration_scores >= threshold
    ).astype(int)

    precision = precision_score(
        y_calibration,
        calibration_predictions,
        zero_division=0
    )

    recall = recall_score(
        y_calibration,
        calibration_predictions,
        zero_division=0
    )

    f1 = f1_score(
        y_calibration,
        calibration_predictions,
        zero_division=0
    )

    print("Threshold:", threshold)
    print("Calibration Precision:", round(precision, 4))
    print("Calibration Recall:", round(recall, 4))
    print("Calibration F1:", round(f1, 4))

    candidates[model_name] = {
        "pipeline": pipeline,
        "threshold": threshold,
        "precision": precision,
        "recall": recall,
        "f1": f1
    }

if not candidates:
    raise RuntimeError("No model achieved the target recall.")

best_name = max(
    candidates,
    key=lambda name: (
        candidates[name]["precision"],
        candidates[name]["f1"]
    )
)

best = candidates[best_name]
best_model = best["pipeline"]
best_threshold = best["threshold"]

print("\n" + "=" * 60)
print("SELECTED MODEL:", best_name)
print("=" * 60)

validation_scores = best_model.decision_function(X_validation)

validation_predictions = (
    validation_scores >= best_threshold
).astype(int)

show_metrics(
    "FINAL VALIDATION RESULTS",
    y_validation,
    validation_predictions
)

validation_results = validation_df.copy()
validation_results["decision_score"] = validation_scores
validation_results["prediction"] = validation_predictions

print("\nFalse Positive Rate by Language:")

for language, group in validation_results[
    validation_results["is_scam"] == 0
].groupby("language"):
    flagged = (group["prediction"] == 1).sum()
    total = len(group)
    rate = flagged / total * 100 if total else 0

    print(f"{language}: {flagged}/{total} ({rate:.2f}%)")

MODEL_DIR.mkdir(parents=True, exist_ok=True)

timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
backup_dir = MODEL_DIR / "backups" / timestamp
backup_dir.mkdir(parents=True, exist_ok=True)

if MODEL_PATH.exists():
    shutil.copy2(MODEL_PATH, backup_dir / "scam_detector.joblib")

if THRESHOLD_PATH.exists():
    shutil.copy2(THRESHOLD_PATH, backup_dir / "scam_threshold.txt")

temporary_model = MODEL_DIR / "scam_detector_new.joblib"
temporary_threshold = MODEL_DIR / "scam_threshold_new.txt"

joblib.dump(best_model, temporary_model)
temporary_threshold.write_text(str(best_threshold))

os.replace(temporary_model, MODEL_PATH)
os.replace(temporary_threshold, THRESHOLD_PATH)

print("\n" + "=" * 60)
print("RETRAINING COMPLETED")
print("=" * 60)
print("Selected model:", best_name)
print("New threshold:", best_threshold)
print("Model saved:", MODEL_PATH)
print("Threshold saved:", THRESHOLD_PATH)
print("Old model backup:", backup_dir)