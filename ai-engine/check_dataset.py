
import pandas as pd
from pathlib import Path

DATA_DIR = Path("dataset/cleaned")

for filename in ["train.csv", "validation.csv"]:
    file_path = DATA_DIR / filename

    print("\n" + "=" * 55)
    print(f"DATASET: {filename}")
    print("=" * 55)

    if not file_path.exists():
        print(f"File not found: {file_path}")
        continue

    df = pd.read_csv(file_path)

    print("\nTotal messages:", len(df))

    print("\nClass Distribution:")
    print(
        df["is_scam"]
        .value_counts()
        .rename(index={0: "Legitimate", 1: "Scam"})
        .to_string()
    )

    print("\nLanguage-wise Distribution:")
    language_stats = (
        df.groupby(["language", "is_scam"])
        .size()
        .unstack(fill_value=0)
        .rename(columns={0: "Legitimate", 1: "Scam"})
    )

    print(language_stats.to_string())

    print("\nMissing Values:")
    print(df[["text", "is_scam", "language"]].isnull().sum())

print("\nDataset inspection completed.")
