# Final Cross-Dataset Evaluation Results

## Chosen Configuration and Selection Method
- **Chosen config:** **V5** (`p >= 0.95 -> 40 points`, `p >= 0.85 -> 20 points`, non-gated), with `ScamRules.C_ML` excluded from `textLooksBad` in `ScamEngine.analyze` so ML never triggers the `+10` plain-phone-number sender rule by itself.
- **How it was chosen:**
  1. Each test set (`test_indian.csv`, `test_uci.csv`) was split into two stratified halves (A and B, `seed = 42`).
  2. On **Indian Half A** (`safe=222`, `scam=63`), 8 configs (`V0`–`V7`) were swept across both simulated senders (`+919800000000` plain phone, `AX-TESTBK` registered sender ID).
  3. **V3** (`p >= 0.90 -> 40, p >= 0.70 -> 25, gated`) initially ranked highest among configs meeting `Safe FPR <= 8%` in both sender modes (`avg SUSPICIOUS+ F1 = 0.6055`), but when tested against the 14 built-in `Samples.kt` cases with the shipping model, its content-rule gate blocked ML on **Sample 4 ("Fake delivery")**, leaving it at `SUSPICIOUS (45)` instead of `expectedWithMl = HIGH`.
  4. Per the selection rule (prefer another qualifying config rather than editing `Samples.kt` or rule points), we selected **V5**, which also satisfies `Safe FPR <= 8%` in both sender modes on Indian Half A (`0.050` phone, `0.032` registered; `avg SUSPICIOUS+ F1 = 0.6005`) and passes **14/14** built-in samples.

---

## Final Rules-Only (`V0`) vs Rules + ML (`V5`) Results (95% Wilson CI, z = 1.96)

*(Evaluated using `ml/out/scam_model_eval.json`, trained without `ScamShield-IN`. Sender IDs are simulated because the public datasets have none.)*

### Indian Half B (`test_indian.csv` held-out half, n = 286: 223 safe, 63 scam)
| Sender | Config | Level | TP | FP | TN | FN | Prec | Recall (95% CI) | F1 | Safe FPR (95% CI) |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :--- | :---: | :--- |
| +919800000000 | V0 (Rules only) | SUSPICIOUS+ | 33 | 9 | 214 | 30 | 0.7857 | 0.5238 [0.403, 0.642] | 0.6286 | 0.0404 [0.021, 0.075] |
| +919800000000 | V5 (Rules + ML) | SUSPICIOUS+ | 34 | 12 | 211 | 29 | 0.7391 | 0.5397 [0.418, 0.657] | 0.6239 | 0.0538 [0.031, 0.092] |
| +919800000000 | V0 (Rules only) | HIGH | 13 | 1 | 222 | 50 | 0.9286 | 0.2063 [0.125, 0.322] | 0.3377 | 0.0045 [0.001, 0.025] |
| +919800000000 | V5 (Rules + ML) | HIGH | 18 | 1 | 222 | 45 | 0.9474 | 0.2857 [0.189, 0.407] | 0.4390 | 0.0045 [0.001, 0.025] |
| AX-TESTBK | V0 (Rules only) | SUSPICIOUS+ | 26 | 4 | 219 | 37 | 0.8667 | 0.4127 [0.300, 0.536] | 0.5591 | 0.0179 [0.007, 0.045] |
| AX-TESTBK | V5 (Rules + ML) | SUSPICIOUS+ | 30 | 7 | 216 | 33 | 0.8108 | 0.4762 [0.358, 0.597] | 0.6000 | 0.0314 [0.015, 0.063] |
| AX-TESTBK | V0 (Rules only) | HIGH | 8 | 0 | 223 | 55 | 1.0000 | 0.1270 [0.066, 0.231] | 0.2254 | 0.0000 [0.000, 0.017] |
| AX-TESTBK | V5 (Rules + ML) | HIGH | 15 | 0 | 223 | 48 | 1.0000 | 0.2381 [0.150, 0.356] | 0.3846 | 0.0000 [0.000, 0.017] |

### UCI SMS Spam Collection (`test_uci.csv`, all rows, n = 5,134: 4,517 safe, 617 scam)
| Sender | Config | Level | TP | FP | TN | FN | Prec | Recall (95% CI) | F1 | Safe FPR (95% CI) |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :--- | :---: | :--- |
| +919800000000 | V0 (Rules only) | SUSPICIOUS+ | 161 | 6 | 4511 | 456 | 0.9641 | 0.2609 [0.228, 0.297] | 0.4107 | 0.0013 [0.001, 0.003] |
| +919800000000 | V5 (Rules + ML) | SUSPICIOUS+ | 169 | 44 | 4473 | 448 | 0.7934 | 0.2739 [0.240, 0.310] | 0.4072 | 0.0097 [0.007, 0.013] |
| +919800000000 | V0 (Rules only) | HIGH | 36 | 0 | 4517 | 581 | 1.0000 | 0.0583 [0.042, 0.080] | 0.1103 | 0.0000 [0.000, 0.001] |
| +919800000000 | V5 (Rules + ML) | HIGH | 47 | 1 | 4516 | 570 | 0.9792 | 0.0762 [0.058, 0.100] | 0.1414 | 0.0002 [0.000, 0.001] |
| AX-TESTBK | V0 (Rules only) | SUSPICIOUS+ | 97 | 0 | 4517 | 520 | 1.0000 | 0.1572 [0.131, 0.188] | 0.2717 | 0.0000 [0.000, 0.001] |
| AX-TESTBK | V5 (Rules + ML) | SUSPICIOUS+ | 119 | 38 | 4479 | 498 | 0.7580 | 0.1929 [0.164, 0.226] | 0.3075 | 0.0084 [0.006, 0.012] |
| AX-TESTBK | V0 (Rules only) | HIGH | 5 | 0 | 4517 | 612 | 1.0000 | 0.0081 [0.003, 0.019] | 0.0161 | 0.0000 [0.000, 0.001] |
| AX-TESTBK | V5 (Rules + ML) | HIGH | 28 | 0 | 4517 | 589 | 1.0000 | 0.0454 [0.032, 0.065] | 0.0868 | 0.0000 [0.000, 0.001] |

---

## Limitations
- The `legit` label in `ScamShield-IN` contains promotional/marketing messages that are not scams, which inflates apparent false positives when an SMS classifier flags marketing wording.
- The UCI SMS Spam Collection `spam` class is mostly older UK promotional spam rather than Indian smishing, so it serves only as a weak cross-check.
- The Indian test set (`test_indian.csv`) has only 571 unique messages (286 in Half B), giving wide Wilson confidence intervals on recall.
- Sender IDs (`+919800000000` and `AX-TESTBK`) are simulated because the public datasets do not include sender headers.
- The shipping model (`app/src/main/assets/scam_model.json`) was additionally trained on `ScamShield-IN` and has no independent test set.
- No real personal SMS messages were used in evaluation.
- The configuration (`V5`) was selected using Indian Half A (plus the 14 built-in `Samples.kt` sanity check) rather than a third independent validation split.
