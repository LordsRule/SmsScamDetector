# Data and licences
The app code and rules are MIT licensed (see LICENSE). The ML model (app/src/main/assets/scam_model.json) was trained on the data below. Raw datasets are NOT in this repository; ml/prepare_data.py downloads them from the original sources. Each dataset keeps its own terms.

| Dataset | Used for | Licence shown by the source (checked 2026-12-13) |
|---|---|---|
| SMS Spam Collection (Almeida and Gomez Hidalgo, UCI) | test only | CC BY 4.0, credit required |
| haxrits/ScamShield-IN (Hugging Face) | training and test | tag "openrail", no dataset card |
| CloveAI/india-spam-sms (Hugging Face) | training | no licence shown, no dataset card |
| ml/data/custom_hinglish.csv | training | own work, MIT |

Citation: Almeida, T. and Hidalgo, J. (2011). SMS Spam Collection [Dataset]. UCI Machine Learning Repository. https://doi.org/10.24432/C5CC84

This is a college project. Check the dataset terms again before any commercial use. This is not legal advice.
