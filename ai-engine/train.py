
import pandas as pd
import joblib
import os

from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.svm import LinearSVC
from sklearn.metrics import classification_report, accuracy_score, f1_score, confusion_matrix

data = pd.read_csv("dataset/scam_messages.csv")

data = data.dropna(subset=["message", "label"])
data["message"] = data["message"].astype(str)
data["label"] = data["label"].str.strip().str.lower()

data = data.drop_duplicates(subset=["message"])

X = data["message"]
y = data["label"]

X_train, X_test, y_train, y_test = train_test_split(
    X,
    y,
    test_size=0.25,
    random_state=42,
    stratify=y
)

models = {
    "Logistic Regression": LogisticRegression(
        max_iter=1000,
        class_weight="balanced"
    ),
    "Linear SVM": LinearSVC(
        class_weight="balanced"
    )
}

os.makedirs("models", exist_ok=True)

results = {}

for name, classifier in models.items():

    pipeline = Pipeline([
        ("tfidf", TfidfVectorizer(
            ngram_range=(1, 2),
            max_features=10000,
            sublinear_tf=True
        )),
        ("classifier", classifier)
    ])

    pipeline.fit(X_train, y_train)

    predictions = pipeline.predict(X_test)

    accuracy = accuracy_score(y_test, predictions)
    f1 = f1_score(
        y_test,
        predictions,
        pos_label="scam",
        zero_division=0
    )

    results[name] = {
        "pipeline": pipeline,
        "f1": f1
    }

    print("\nMODEL:", name)
    print("Accuracy:", round(accuracy, 4))
    print("Scam F1-score:", round(f1, 4))

    print(classification_report(
        y_test,
        predictions,
        zero_division=0
    ))

    print("Confusion Matrix:")
    print(confusion_matrix(
        y_test,
        predictions,
        labels=["legitimate", "scam"]
    ))

best_model_name = max(
    results,
    key=lambda name: results[name]["f1"]
)

best_model = results[best_model_name]["pipeline"]

joblib.dump(
    best_model,
    "models/scam_detector.joblib"
)

print("\nBest Model:", best_model_name)
print("Model saved successfully.")
