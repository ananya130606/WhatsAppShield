
import pandas as pd
from pathlib import Path

DATA_DIR = Path("dataset/processed")
OUTPUT_DIR = Path("dataset/cleaned")
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

splits = {}

for name in ["train", "validation", "test"]:
    df = pd.read_csv(DATA_DIR / f"{name}.csv")

    df["normalized_text"] = (
        df["text"]
        .fillna("")
        .astype(str)
        .str.lower()
        .str.replace(r"\s+", " ", regex=True)
        .str.strip()
    )

    splits[name] = df

all_data = pd.concat(splits.values(), ignore_index=True)

conflicting_texts = (
    all_data.groupby("normalized_text")["is_scam"]
    .nunique()
)

conflicting_texts = set(
    conflicting_texts[conflicting_texts > 1].index
)

print("Conflicting messages removed:", len(conflicting_texts))

seen_messages = set()

for name in ["train", "validation", "test"]:
    df = splits[name].copy()

    original_count = len(df)

    df = df[
        ~df["normalized_text"].isin(conflicting_texts)
    ]

    df = df.drop_duplicates(
        subset="normalized_text",
        keep="first"
    )

    before_overlap_removal = len(df)

    df = df[
        ~df["normalized_text"].isin(seen_messages)
    ]

    seen_messages.update(df["normalized_text"].tolist())

    df = df.drop(columns=["normalized_text"])

    df.to_csv(OUTPUT_DIR / f"{name}.csv", index=False)

    print(f"\n{name.upper()}")
    print("Original rows:", original_count)
    print("Final rows:", len(df))
    print("Removed:", original_count - len(df))
    print("\nClass distribution:")
    print(df["is_scam"].value_counts())

print("\nClean dataset saved successfully.")
