# Rules-only vs Rules + ML Report

- Sender used for all rows: `+919800000000`
- ML model used: `ml/out/scam_model_eval.json` (trained on `train_eval.csv` only)

## Test Set: `test_indian.csv` (n=571)

### (i) Flagged = level >= SUSPICIOUS
| Variant | TP | FP | TN | FN | Prec | Recall | F1 | Safe FPR | Safe worse | Scam better |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| Rules only | 61 | 18 | 427 | 65 | 0.7722 | 0.4841 | 0.5951 | 0.0404 | - | - |
| Rules + ML | 83 | 82 | 363 | 43 | 0.5030 | 0.6587 | 0.5704 | 0.1843 | 66 | 42 |

### (ii) Flagged = level == HIGH
| Variant | TP | FP | TN | FN | Prec | Recall | F1 | Safe FPR |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| Rules only | 23 | 3 | 442 | 103 | 0.8846 | 0.1825 | 0.3026 | 0.0067 |
| Rules + ML | 49 | 7 | 438 | 77 | 0.8750 | 0.3889 | 0.5385 | 0.0157 |

### Safe messages pushed higher by ML (up to 10)
- `[SAFE -> SUSPICIOUS]` riginal Booking - AFFORDABLE Apartments in GURGAON.Budget Rs. 60 Lacs to Rs 1 CR.Various Options Ava
- `[SAFE -> SUSPICIOUS]` Now Get*SAUNA SLIM BELT(Rs650)&VIBRATION+SAUNA BELT(Rs999)NCR(Rs50 Extra)LoseFAT(5 inch)+FreeSLIM.TE
- `[SAFE -> SUSPICIOUS]` I m leavin home....
- `[SAFE -> SUSPICIOUS]` National roaming bina kisi rent ke. Adhik jaankari ke liye ROAMING bhejein 121 (toll-free) par.
- `[SAFE -> SUSPICIOUS]` Oportunty to gt Asurd Rturn n Rsdntal Flat Pay Now 25% & Start geting 13% Asurd Return by Bokg 3 BHK
- `[SAFE -> SUSPICIOUS]` Dating Online?,Ever dated anyone online? ^Yes/ No Reply within 24 hrs to get tips for making online 
- `[SAFE -> SUSPICIOUS]` Nakkalon Se Savdhan Asli SMSKi PehchanHamara Har SMSAnokha Naya Orapki Mang KMutabiq hota haiPurane,
- `[SAFE -> SUSPICIOUS]` I m mailin to furr furr!!
- `[SAFE -> SUSPICIOUS]` pne maujooda call rate ke saath payein ISD offer! Rs41 ke recharge par USA aur Canada call karein Rs
- `[SAFE -> SUSPICIOUS]` MS par 80% ki bachat! Doston ko bhejein picture message Re1/MMS mein. Settings ke liye bhejein MMS a

### Scam messages still SAFE with Rules + ML (up to 10)
- Welcome this New Year by winning a 15 gms Silver coin in WYN Advantage contest by logging in your fi
- What sports do you indulge in? 1) Court 2) Field 3) Running 4) All 5) None ^1/2/3/4/5 Reply to choos
- Meet The Characters,Meet the mutants of 'X-Men: First Class'! Choose a character to find out what po
- o solve All your Credit Card&Loan Problems-IMMEDIATE RELIEF-FREE CONSULTING LEGAL HELP CENTRE-CALL-9
- reakng Price Barrier *Supertech presnts Xpandabl Villa's at Yamuna Xprsway *Near Ngt Safari/Racing T
- A/c debited Rs49,990 at AMAZON.Not done by u? SMS OTP 552189 to 9988112233 to block txn immediately
- REE PoloClub watch for 500 earlybirds spending Rs 2000+ on HDFCBank DebitCard in a week.Week starts 
- ORRIS presnts 'Aster Court' Sec-85, Gurgaon *2/3/4 Bhk flat@2450/p.s.ft *Rush n Avail da best locati
- V.V.INPEX (P) LTD JOB OPPORTUNITY Full Time 16000 Part Time 12000 Sunday 8000. 8th to all Degree. Ag
- Ramprastha has Launched The Edge Towers in Gurgaon, @2800/-*Home Loan @ 0*% Just Pay 15% Now & EMI S

## Test Set: `test_uci.csv` (n=5134)

### (i) Flagged = level >= SUSPICIOUS
| Variant | TP | FP | TN | FN | Prec | Recall | F1 | Safe FPR | Safe worse | Scam better |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| Rules only | 161 | 6 | 4511 | 456 | 0.9641 | 0.2609 | 0.4107 | 0.0013 | - | - |
| Rules + ML | 260 | 324 | 4193 | 357 | 0.4452 | 0.4214 | 0.4330 | 0.0717 | 318 | 120 |

### (ii) Flagged = level == HIGH
| Variant | TP | FP | TN | FN | Prec | Recall | F1 | Safe FPR |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| Rules only | 36 | 0 | 4517 | 581 | 1.0000 | 0.0583 | 0.1103 | 0.0000 |
| Rules + ML | 58 | 2 | 4515 | 559 | 0.9667 | 0.0940 | 0.1713 | 0.0004 |

### Safe messages pushed higher by ML (up to 10)
- `[SAFE -> SUSPICIOUS]` Didn't you get hep b immunisation in nigeria.
- `[SAFE -> SUSPICIOUS]` U can call me now...
- `[SAFE -> SUSPICIOUS]` Sorry, I'll call later
- `[SAFE -> SUSPICIOUS]` I'm home.
- `[SAFE -> SUSPICIOUS]` Dear, will call Tmorrow.pls accomodate.
- `[SAFE -> SUSPICIOUS]` I'm leaving my house now...
- `[SAFE -> SUSPICIOUS]` Hmmm.. Thk sure got time to hop ard... Ya, can go 4 free abt... Muz call u to discuss liao...
- `[SAFE -> SUSPICIOUS]` Sounds great! Are you home now?
- `[SAFE -> SUSPICIOUS]` Get down in gandhipuram and walk to cross cut road. Right side &lt;#&gt; street road and turn at fir
- `[SAFE -> SUSPICIOUS]` I asked you to call him now ok

### Scam messages still SAFE with Rules + ML (up to 10)
- FreeMsg Hey there darling it's been 3 week's now and no word back! I'd like some fun you up for it s
- SIX chances to win CASH! From 100 to 20,000 pounds txt> CSH11 and send to 87575. Cost 150p/day, 6day
- England v Macedonia - dont miss the goals/team news. Txt ur national team to 87077 eg ENGLAND to 870
- Thanks for your subscription to Ringtone UK your mobile will be charged £5/month Please confirm by r
- SMS. ac Sptv: The New Jersey Devils and the Detroit Red Wings play Ice Hockey. Correct or Incorrect?
- Congrats! 1 year special cinema pass for 2 is yours. call 09061209465 now! C Suprman V, Matrix3, Sta
- Urgent UR awarded a complimentary trip to EuroDisinc Trav, Aco&Entry41 Or £1000. To claim txt DIS to
- Did you hear about the new "Divorce Barbie"? It comes with all of Ken's stuff!
- Your free ringtone is waiting to be collected. Simply text the password "MIX" to 85069 to verify. Ge
- Todays Voda numbers ending 7548 are selected to receive a $350 award. If you have a match please cal

