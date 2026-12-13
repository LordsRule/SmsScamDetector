import json
import os
import re
import numpy as np
import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import confusion_matrix, f1_score, precision_score, recall_score
from sklearn.naive_bayes import MultinomialNB
from sklearn.svm import LinearSVC

BASE_DIR = os.path.dirname(__file__)
DATA_DIR = os.path.join(BASE_DIR, "data")
OUT_DIR = os.path.join(BASE_DIR, "out")
ASSETS_DIR = os.path.join(os.path.dirname(BASE_DIR), "app", "src", "main", "assets")

WEIGHT_MAP = {"S1": 1.0, "S2": 0.5, "S3": 2.0, "S4": 2.0}


def prep(t: str) -> str:
    t = t.lower()
    t = re.sub(r"(https?://|www\.)\S+", " ", t)
    t = re.sub(r"\d+", " numtok ", t)
    return t


SAMPLES = [
    ("1. Fake bank", "HIGH", "Your bank account will be blocked today. Verify now: https://secure-bank-verify.example.test/login"),
    ("2. Fake KYC", "HIGH", "Dear customer, your KYC has expired. Update immediately or your account will be suspended: http://kyc-update.example.test"),
    ("3. Fake lottery", "HIGH", "Congratulations! You have won ₹50,000. Click to claim: https://claim-prize.example.test"),
    ("4. Fake delivery", "HIGH", "Your parcel is held. Pay ₹10 redelivery fee: http://track-parcel.example.test/pay"),
    ("5. Normal message", "SAFE", "Hi, are we meeting at 6 pm today? Bring the notes."),
    ("6. Normal message with a safe link", "SAFE", "Meeting notes: https://example.com/notes"),
    ("7. OTP request, no link", "SUSPICIOUS", "Sir, I am calling from bank support. Please share your OTP 482913 to stop the transaction."),
    ("8. Real-style OTP message", "SAFE", "123456 is your OTP for login. Do not share it with anyone."),
    ("9. Hinglish KYC scam", "HIGH", "Aapka account band ho jayega. Turant KYC update karein: http://kyc-help.example.test"),
    ("10. Shortened link", "SUSPICIOUS", "Your refund is ready. Collect: bit.ly/3AbCdEf"),
    ("11. Electricity cut threat", "HIGH", "Dear consumer your electricity power will be disconnected tonight as previous bill not updated. Call officer immediately"),
    ("12. UPI collect trick", "HIGH", "Rs 4999 collect request pending on your UPI. Enter UPI PIN to receive money: http://pay-recv.example.test"),
    ("13. Genuine debit alert", "SAFE", "Rs 1,250.00 debited from a/c XX1234 on 27-Nov via UPI to SWIGGY. Not you? Call 18002586161"),
    ("14. Hinglish chat with a friend", "SAFE", "bhai kal 6 baje milte hain, notes le aana"),
]


def make_vectorizer() -> TfidfVectorizer:
    return TfidfVectorizer(
        preprocessor=prep,
        ngram_range=(1, 2),
        min_df=2,
        max_features=5000,
        sublinear_tf=True,
        token_pattern=r"(?u)\b\w\w+\b",
    )


def eval_metrics(y_true, y_pred):
    p = precision_score(y_true, y_pred, pos_label=1, zero_division=0)
    r = recall_score(y_true, y_pred, pos_label=1, zero_division=0)
    f1 = f1_score(y_true, y_pred, pos_label=1, zero_division=0)
    tn, fp, _, _ = confusion_matrix(y_true, y_pred, labels=[0, 1]).ravel()
    fpr = fp / (tn + fp) if (tn + fp) > 0 else 0.0
    return p, r, f1, fpr


def export_model(vec: TfidfVectorizer, lr: LogisticRegression, path: str):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    vocab_py = {k: int(v) for k, v in vec.vocabulary_.items()}
    model_json = {
        "vocab": vocab_py,
        "idf": [float(x) for x in vec.idf_.tolist()],
        "coef": [float(x) for x in lr.coef_[0].tolist()],
        "bias": float(lr.intercept_[0]),
    }
    with open(path, "w", encoding="utf-8") as f:
        json.dump(model_json, f, ensure_ascii=False)
    size_kb = os.path.getsize(path) / 1024.0
    print(f"Exported {path} ({size_kb:.1f} KB, vocab={len(vocab_py)})")


def main():
    os.makedirs(OUT_DIR, exist_ok=True)

    # 1. EVALUATION MODEL (fit on train_eval.csv only)
    train_eval = pd.read_csv(os.path.join(DATA_DIR, "train_eval.csv"))
    vec_eval = make_vectorizer()
    X_tr = vec_eval.fit_transform(train_eval["text"].astype(str))
    y_tr = train_eval["label"].astype(int).values
    w_tr = train_eval["source"].map(WEIGHT_MAP).fillna(1.0).values

    lr_eval = LogisticRegression(C=5, class_weight="balanced", max_iter=1000)
    lr_eval.fit(X_tr, y_tr, sample_weight=w_tr)

    nb_eval = MultinomialNB()
    nb_eval.fit(X_tr, y_tr)

    svm_eval = LinearSVC()
    svm_eval.fit(X_tr, y_tr)

    test_sets = []
    for set_name, fname in [("indian", "test_indian.csv"), ("uci", "test_uci.csv"), ("real", "test_real.csv")]:
        p = os.path.join(DATA_DIR, fname)
        if os.path.exists(p):
            test_sets.append((set_name, pd.read_csv(p)))

    for set_name, tdf in test_sets:
        X_te = vec_eval.transform(tdf["text"].astype(str))
        y_te = tdf["label"].astype(int).values

        print(f"\n=== Evaluation Model on test_{set_name}.csv (n={len(tdf)}) ===")
        print(f"{'Model':<22} {'Prec':>8} {'Recall':>8} {'F1':>8} {'Safe FPR':>10}")
        for mname, model in [("LogisticRegression", lr_eval), ("MultinomialNB", nb_eval), ("LinearSVC", svm_eval)]:
            preds = model.predict(X_te)
            p, r, f1, fpr = eval_metrics(y_te, preds)
            print(f"{mname:<22} {p:8.4f} {r:8.4f} {f1:8.4f} {fpr:10.4f}")

        lr_preds = lr_eval.predict(X_te)
        lr_probs = lr_eval.predict_proba(X_te)[:, 1]
        cm = confusion_matrix(y_te, lr_preds, labels=[0, 1])
        print(f"\nLogisticRegression Confusion Matrix (test_{set_name}):")
        print(cm)

        safe_probs = lr_probs[y_te == 0]
        print(f"Share of SAFE test_{set_name} rows above thresholds:")
        for th in [0.50, 0.70, 0.90]:
            cnt = int(np.sum(safe_probs >= th))
            sh = float(np.mean(safe_probs >= th)) if len(safe_probs) > 0 else 0.0
            print(f"  >= {th:.2f}: {cnt}/{len(safe_probs)} ({sh * 100:.2f}%)")

        probs_out = pd.DataFrame({"text": tdf["text"].astype(str), "label": y_te, "prob": lr_probs})
        probs_out.to_csv(os.path.join(OUT_DIR, f"probs_{set_name}.csv"), index=False)

    print("\n=== Samples 1-14 Probabilities (Evaluation Model) ===")
    sample_texts = [s[2] for s in SAMPLES]
    sample_probs = lr_eval.predict_proba(vec_eval.transform(sample_texts))[:, 1]
    for (title, expected, _), prob in zip(SAMPLES, sample_probs):
        print(f"  {title:<34} target={expected:<10} prob={prob:.4f}")

    export_model(vec_eval, lr_eval, os.path.join(OUT_DIR, "scam_model_eval.json"))

    # 2. SHIPPING MODEL (fit on train_ship.csv = S1 + S2 + S4)
    train_ship = pd.read_csv(os.path.join(DATA_DIR, "train_ship.csv"))
    vec_ship = make_vectorizer()
    X_ship = vec_ship.fit_transform(train_ship["text"].astype(str))
    y_ship = train_ship["label"].astype(int).values
    w_ship = train_ship["source"].map(WEIGHT_MAP).fillna(1.0).values

    lr_ship = LogisticRegression(C=5, class_weight="balanced", max_iter=1000)
    lr_ship.fit(X_ship, y_ship, sample_weight=w_ship)

    export_model(vec_ship, lr_ship, os.path.join(ASSETS_DIR, "scam_model.json"))

    # Regenerate 8 parity cases (4 scam + 4 safe, >= 2 containing URLs) using SHIPPING model
    indian_df = test_sets[0][1]
    has_url = indian_df["text"].astype(str).str.contains(r"https?://|www\.", regex=True)
    scam_url = indian_df[(indian_df["label"] == 1) & has_url]["text"].astype(str).head(1).tolist()
    if not scam_url:
        scam_url = ["Your bank account will be blocked today. Verify now: https://secure-bank-verify.example.test/login"]
    scam_other = indian_df[(indian_df["label"] == 1) & ~has_url]["text"].astype(str).head(4 - len(scam_url)).tolist()

    safe_url = indian_df[(indian_df["label"] == 0) & has_url]["text"].astype(str).head(1).tolist()
    if not safe_url:
        safe_url = ["Meeting notes: https://example.com/notes"]
    safe_other = indian_df[(indian_df["label"] == 0) & ~has_url]["text"].astype(str).head(4 - len(safe_url)).tolist()

    parity_texts = scam_url + scam_other + safe_url + safe_other
    parity_probs = lr_ship.predict_proba(vec_ship.transform(parity_texts))[:, 1]
    parity_cases = [{"text": txt, "prob": float(pr)} for txt, pr in zip(parity_texts, parity_probs)]
    parity_path = os.path.join(BASE_DIR, "parity_cases.json")
    with open(parity_path, "w", encoding="utf-8") as f:
        json.dump(parity_cases, f, ensure_ascii=False, indent=2)
    print(f"Exported {len(parity_cases)} parity cases to {parity_path}")


if __name__ == "__main__":
    main()
