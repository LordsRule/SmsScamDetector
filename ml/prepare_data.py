import io
import os
import re
import urllib.request
import zipfile
import pandas as pd
from datasets import load_dataset
from sklearn.model_selection import train_test_split

DATA_DIR = os.path.join(os.path.dirname(__file__), "data")
UCI_URL = "https://archive.ics.uci.edu/static/public/228/sms+spam+collection.zip"


def normalize_for_dedup(text: str) -> str:
    t = text.lower()
    t = re.sub(r"(https?://|www\.)\S+", " ", t)
    t = re.sub(r"\d+", " numtok ", t)
    return re.sub(r"\s+", " ", t).strip()


def clean_df(df: pd.DataFrame, source: str) -> pd.DataFrame:
    out = df[["text", "label"]].copy()
    out["text"] = out["text"].where(out["text"].notna(), "").astype(str).str.strip()
    out = out[out["text"] != ""]
    out["label"] = out["label"].astype(int)
    out["source"] = source
    out["norm_text"] = out["text"].map(normalize_for_dedup)
    return out


def print_stats(name: str, df: pd.DataFrame):
    counts = df["label"].value_counts().to_dict()
    print(
        f"  {name:<16} total={len(df):<5} safe(0)={counts.get(0, 0):<5} "
        f"scam(1)={counts.get(1, 0):<5} scam_ratio={df['label'].mean():.3f}"
    )


def load_uci() -> pd.DataFrame | None:
    try:
        req = urllib.request.Request(UCI_URL, headers={"User-Agent": "Mozilla/5.0"})
        with urllib.request.urlopen(req, timeout=30) as resp:
            raw_bytes = resp.read()
        with zipfile.ZipFile(io.BytesIO(raw_bytes)) as zf:
            with zf.open("SMSSpamCollection") as f:
                lines = f.read().decode("utf-8", errors="replace").splitlines()
        rows = []
        for line in lines:
            parts = line.split("\t", 1)
            if len(parts) != 2:
                continue
            lbl_str, txt = parts[0].strip().lower(), parts[1].strip()
            if lbl_str not in ("ham", "spam") or not txt:
                continue
            rows.append((txt, 1 if lbl_str == "spam" else 0))
        return clean_df(pd.DataFrame(rows, columns=["text", "label"]), "UCI")
    except Exception as e:
        print(f"Skipping test_uci.csv (download/parse failed): {e}")
        return None


def main():
    os.makedirs(DATA_DIR, exist_ok=True)

    # S1: haxrits/ScamShield-IN
    ds1 = load_dataset("haxrits/ScamShield-IN", split="train")
    df1_raw = ds1.to_pandas()
    if "fraud_type" in df1_raw.columns:
        df1_raw[["message", "label", "fraud_type"]].to_csv(
            os.path.join(DATA_DIR, "scamshield_fraud_types.csv"), index=False
        )
    df1_raw["text"] = df1_raw["message"]
    df1_raw["label"] = df1_raw["label"].astype(str).str.strip().str.lower().map({"fraud": 1, "legit": 0})
    df1_raw = df1_raw[df1_raw["label"].isin([0, 1])]
    s1 = clean_df(df1_raw, "S1")

    # S2: CloveAI/india-spam-sms
    ds2 = load_dataset("CloveAI/india-spam-sms", split="train")
    df2_raw = ds2.to_pandas()
    df2_raw = df2_raw[df2_raw["label"].isin([0, 1])]
    s2 = clean_df(df2_raw, "S2")

    # S4: custom_hinglish.csv
    s4_path = os.path.join(DATA_DIR, "custom_hinglish.csv")
    s4 = clean_df(pd.read_csv(s4_path), "S4") if os.path.exists(s4_path) else pd.DataFrame(
        columns=["text", "label", "source", "norm_text"]
    )

    # Deduplicate each source individually first
    s1_dedup = s1.drop_duplicates(subset=["norm_text"], keep="first")
    s2_dedup = s2.drop_duplicates(subset=["norm_text"], keep="first")
    s4_dedup = s4.drop_duplicates(subset=["norm_text"], keep="first")

    # Cap S2 at 5000 stratified rows
    if len(s2_dedup) > 5000:
        s2_cap, _ = train_test_split(s2_dedup, train_size=5000, stratify=s2_dedup["label"], random_state=42)
    else:
        s2_cap = s2_dedup

    # 1. train_eval.csv = S2 + S4 (deduped)
    train_eval_raw = pd.concat([s2_cap, s4_dedup], ignore_index=True)
    train_eval = train_eval_raw.drop_duplicates(subset=["norm_text"], keep="first")
    eval_norms = set(train_eval["norm_text"])

    # 2. test_indian.csv = S1 deduped minus overlaps with train_eval
    test_indian = s1_dedup[~s1_dedup["norm_text"].isin(eval_norms)].copy()
    indian_overlap_dropped = len(s1_dedup) - len(test_indian)

    # 3. test_uci.csv (optional)
    uci_df = load_uci()
    test_uci = None
    uci_overlap_dropped = 0
    if uci_df is not None:
        uci_dedup = uci_df.drop_duplicates(subset=["norm_text"], keep="first")
        test_uci = uci_dedup[~uci_dedup["norm_text"].isin(eval_norms)].copy()
        uci_overlap_dropped = len(uci_dedup) - len(test_uci)

    # 4. train_ship.csv = S1 + S2 + S4 (deduped)
    train_ship_raw = pd.concat([s1_dedup, s2_cap, s4_dedup], ignore_index=True)
    train_ship = train_ship_raw.drop_duplicates(subset=["norm_text"], keep="first")

    # 5. Optional my_real_sms.csv -> test_real.csv
    s3_path = os.path.join(DATA_DIR, "my_real_sms.csv")
    test_real = None
    real_overlap_dropped = 0
    if os.path.exists(s3_path):
        s3 = clean_df(pd.read_csv(s3_path), "S3").drop_duplicates(subset=["norm_text"], keep="first")
        test_real = s3[~s3["norm_text"].isin(eval_norms)].copy()
        real_overlap_dropped = len(s3) - len(test_real)

    # Write outputs
    train_eval[["text", "label", "source"]].to_csv(os.path.join(DATA_DIR, "train_eval.csv"), index=False)
    train_ship[["text", "label", "source"]].to_csv(os.path.join(DATA_DIR, "train_ship.csv"), index=False)
    test_indian[["text", "label"]].to_csv(os.path.join(DATA_DIR, "test_indian.csv"), index=False)
    if test_uci is not None:
        test_uci[["text", "label"]].to_csv(os.path.join(DATA_DIR, "test_uci.csv"), index=False)
    if test_real is not None:
        test_real[["text", "label"]].to_csv(os.path.join(DATA_DIR, "test_real.csv"), index=False)

    print("\n=== Cross-Dataset Preparation Summary ===")
    print_stats("train_eval.csv", train_eval)
    print_stats("train_ship.csv", train_ship)
    print_stats("test_indian.csv", test_indian)
    if test_uci is not None:
        print_stats("test_uci.csv", test_uci)
    if test_real is not None:
        print_stats("test_real.csv", test_real)

    print("\n=== Overlap & Dedup Drops ===")
    print(f"  S1 dedup: {len(s1)} -> {len(s1_dedup)} (dropped {len(s1) - len(s1_dedup)})")
    print(f"  S2 dedup: {len(s2)} -> {len(s2_dedup)} (capped to {len(s2_cap)})")
    print(f"  S4 dedup: {len(s4)} -> {len(s4_dedup)} (dropped {len(s4) - len(s4_dedup)})")
    print(f"  test_indian overlap with train_eval dropped: {indian_overlap_dropped}")
    if test_uci is not None:
        print(f"  test_uci dedup: {len(uci_df)} -> {len(uci_dedup)}; overlap with train_eval dropped: {uci_overlap_dropped}")
    if test_real is not None:
        print(f"  test_real overlap with train_eval dropped: {real_overlap_dropped}")

    if len(test_indian) < 300 or test_indian["label"].nunique() < 2:
        raise RuntimeError(f"test_indian.csv check failed: rows={len(test_indian)}, labels={test_indian['label'].unique()}")


if __name__ == "__main__":
    main()
