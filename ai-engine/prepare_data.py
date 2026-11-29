
from datasets import load_dataset
import pandas as pd
import re
from pathlib import Path

DATASET_NAME = "sidzzz07/scamshield-dataset"

OUTPUT_DIR = Path("dataset/processed")
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

dataset = load_dataset(DATASET_NAME)

frames = {}

for split_name, split_data in dataset.items():
    df = split_data.to_pandas()

    df = df[[
        "id",
        "text",
        "language",
        "source_dataset",
        "is_scam",
        "split_group"
    ]].copy()

    df = df.dropna(subset=["text", "is_scam"])
    df["text"] = df["text"].astype(str).str.strip()
    df["is_scam"] = df["is_scam"].astype(int)

    df = df[df["text"] != ""]

    df["normalized_text"] = (
        df["text"]
        .str.lower()
        .str.replace(r"\s+", " ", regex=True)
        .str.strip()
    )

    frames[split_name] = df

    output_path = OUTPUT_DIR / f"{split_name}.csv"
    df.drop(columns=["normalized_text"]).to_csv(
        output_path,
        index=False
    )

    print(f"\n{split_name.upper()}")
    print("Rows:", len(df))
    print("Duplicates:", df["normalized_text"].duplicated().sum())
    print("\nLabel distribution:")
    print(df["is_scam"].value_counts())

print("\nCROSS-SPLIT DUPLICATE AUDIT")

for first, second in [
    ("train", "validation"),
    ("train", "test"),
    ("validation", "test")
]:
    first_texts = set(frames[first]["normalized_text"])
    second_texts = set(frames[second]["normalized_text"])

    overlap = first_texts.intersection(second_texts)

    print(f"{first} vs {second}: {len(overlap)} duplicate messages")

all_data = pd.concat(frames.values(), ignore_index=True)

conflicts = (
    all_data.groupby("normalized_text")["is_scam"]
    .nunique()
)

print("\nMessages with conflicting labels:", (conflicts > 1).sum())

print("\nLanguage distribution:")
print(all_data["language"].value_counts())

print("\nSource distribution:")
print(all_data["source_dataset"].value_counts())

print("\nDataset exported successfully.")
