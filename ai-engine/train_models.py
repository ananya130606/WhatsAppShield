
import pandas as pd
import joblib

from pathlib import Path
from sklearn.pipeline import Pipeline, FeatureUnion
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.svm import LinearSVC
from sklearn.metrics import (
    accuracy_score,
    precision_score,
    recall_score,
    f1_score,
    classification_report,
    confusion_matrix
)

DATA_DIR = Path("dataset/cleaned")
MODEL_DIR = Path("models")
MODEL_DIR.mkdir(parents=True, exist_ok=True)

train_df = pd.read_csv(DATA_DIR / "train.csv")
val_df = pd.read_csv(DATA_DIR / "validation.csv")

X_train = train_df["text"].fillna("").astype(str)
y_train = train_df["is_scam"].astype(int)

X_val = val_df["text"].fillna("").astype(str)
y_val = val_df["is_scam"].astype(int)

models = {
    "Logistic Regression": LogisticRegression(
        max_iter=2000,
        class_weight="balanced"
    ),
    "Linear SVM": LinearSVC(
        class_weight="balanced"
    )
}

results = {}

for model_name, classifier in models.items():

    print("\n" + "=" * 50)
    print("TRAINING:", model_name)
    print("=" * 50)

    features = FeatureUnion([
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

    pipeline = Pipeline([
        ("features", features),
        ("classifier", classifier)
    ])

    pipeline.fit(X_train, y_train)

    predictions = pipeline.predict(X_val)

    accuracy = accuracy_score(y_val, predictions)
    precision = precision_score(
        y_val, predictions, zero_division=0
    )
    recall = recall_score(
        y_val, predictions, zero_division=0
    )
    scam_f1 = f1_score(
        y_val, predictions, zero_division=0
    )

    print("Accuracy:", round(accuracy, 4))
    print("Scam Precision:", round(precision, 4))
    print("Scam Recall:", round(recall, 4))
    print("Scam F1-score:", round(scam_f1, 4))

    print("\nClassification Report:")
    print(classification_report(
        y_val,
        predictions,
        labels=[0, 1],
        target_names=["legitimate", "scam"],
        zero_division=0
    ))

    print("Confusion Matrix:")
    print(confusion_matrix(y_val, predictions, labels=[0, 1]))

    print("\nLanguage-wise Performance:")

    for language in sorted(val_df["language"].dropna().unique()):
        indices = val_df["language"] == language

        language_true = y_val[indices]
        language_pred = predictions[indices]

        print(f"\n{language}")
        print("Messages:", len(language_true))
        print(
            classification_report(
                language_true,
                language_pred,
                labels=[0, 1],
                target_names=["legitimate", "scam"],
                zero_division=0
            )
        )

    results[model_name] = {
        "pipeline": pipeline,
        "f1": scam_f1,
        "accuracy": accuracy
    }

best_name = max(
    results,
    key=lambda name: results[name]["f1"]
)

best_model = results[best_name]["pipeline"]

joblib.dump(
    best_model,
    MODEL_DIR / "scam_detector.joblib"
)

print("\n" + "=" * 50)
print("MODEL COMPARISON")
print("=" * 50)

for name, result in results.items():
    print(
        name,
        "| Accuracy:", round(result["accuracy"], 4),
        "| Scam F1:", round(result["f1"], 4)
    )

print("\nBest Model:", best_name)
print("Model saved successfully.")
