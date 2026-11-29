from datasets import load_dataset
import pandas as pd

dataset = load_dataset("sidzzz07/scamshield-dataset")

print("\nAVAILABLE SPLITS")
print(dataset)

for split_name, split_data in dataset.items():
    df = split_data.to_pandas()

    print(f"\n{'=' * 45}")
    print(f"SPLIT: {split_name}")
    print(f"TOTAL ROWS: {len(df)}")

    print("\nCOLUMNS:")
    print(df.columns.tolist())

    print("\nSCAM / LEGITIMATE DISTRIBUTION:")
    print(df["is_scam"].value_counts(dropna=False))

    print("\nLANGUAGE DISTRIBUTION:")
    print(df["language"].value_counts(dropna=False))

    print("\nSOURCE DATASET DISTRIBUTION:")
    print(df["source_dataset"].value_counts(dropna=False))

    print("\nSAMPLE MESSAGES:")
    print(df[["text", "is_scam", "language"]].head(5).to_string(index=False))