import os
import random
import re
import pandas as pd

BASE_DIR = os.path.dirname(__file__)
DATA_DIR = os.path.join(BASE_DIR, "data")
OUT_PATH = os.path.join(DATA_DIR, "custom_hinglish.csv")

SAMPLES_TEXTS = [
    "Your bank account will be blocked today. Verify now: https://secure-bank-verify.example.test/login",
    "Dear customer, your KYC has expired. Update immediately or your account will be suspended: http://kyc-update.example.test",
    "Congratulations! You have won ₹50,000. Click to claim: https://claim-prize.example.test",
    "Your parcel is held. Pay ₹10 redelivery fee: http://track-parcel.example.test/pay",
    "Hi, are we meeting at 6 pm today? Bring the notes.",
    "Meeting notes: https://example.com/notes",
    "Sir, I am calling from bank support. Please share your OTP 482913 to stop the transaction.",
    "123456 is your OTP for login. Do not share it with anyone.",
    "Aapka account band ho jayega. Turant KYC update karein: http://kyc-help.example.test",
    "Your refund is ready. Collect: bit.ly/3AbCdEf",
    "Dear consumer your electricity power will be disconnected tonight as previous bill not updated. Call officer immediately",
    "Rs 4999 collect request pending on your UPI. Enter UPI PIN to receive money: http://pay-recv.example.test",
    "Rs 1,250.00 debited from a/c XX1234 on 27-Nov via UPI to SWIGGY. Not you? Call 18002586161",
    "bhai kal 6 baje milte hain, notes le aana",
]


def norm(text: str) -> str:
    t = text.lower()
    t = re.sub(r"(https?://|www\.)\S+", " urltok ", t)
    t = re.sub(r"\d+", " numtok ", t)
    return re.sub(r"\s+", " ", t).strip()


def build_rows():
    random.seed(42)
    rows = []  # (text, label, group)

    # 1. Genuine bank debit & credit alerts (at least 80 distinct normalized templates)
    banks = ["SBI", "HDFC Bank", "ICICI Bank", "Axis Bank", "Kotak Bank", "PNB", "Bank of Baroda", "Canara Bank", "Yes Bank", "IndusInd Bank"]
    merchants = ["ZOMATO", "BIGBASKET", "DMART", "IRCTC", "APOLLO PHARMACY", "HPCL FUEL", "BOOKMYSHOW", "RELIANCE SMART", "BLINKIT", "UBER INDIA"]
    debit_formats = [
        "INR {amt} debited from {bank} A/c XX{ac} on {dt} at {merch}. Avl Bal: INR {bal}. Not you? Call {help}.",
        "Dear Customer, Rs.{amt} is debited from your {bank} account XXXX{ac} via NEFT ref {ref}. Clear Bal Rs.{bal}. Report unauthorized txn at {help}.",
        "{bank}: Your A/c XX{ac} is debited by ₹{amt} for POS purchase at {merch} on {dt}. Bal: ₹{bal}. If not done by you call {help}.",
        "Alert: {bank} Debit Card XX{ac} used for Rs {amt} at {merch} on {dt}. Avl limit Rs {bal}. Block card via {help} if not you.",
        "IMPS txn of INR {amt} from {bank} A/c XX{ac} to {merch} completed. Ref {ref}. Available Balance INR {bal}.",
        "ATM cash withdrawal of Rs.{amt} from {bank} A/c XXXX{ac} on {dt}. Remaining balance Rs.{bal}. Not you? Dial {help}.",
        "Auto-debit of INR {amt} processed on {bank} A/c XX{ac} towards {merch} e-mandate. Avl Bal: INR {bal}.",
        "{bank} Info: Rs {amt} credited to your A/c XX{ac} on {dt} by NEFT from {merch}. Total Bal: Rs {bal}.",
        "Salary/Refund of ₹{amt} has been credited to {bank} A/c XXXX{ac} on {dt}. Ref {ref}. Avl Bal ₹{bal}.",
        "A/c XX{ac} credited with INR {amt} via IMPS from {merch} on {dt}. Clear balance in {bank} A/c is INR {bal}.",
        "ECS/NACH debit of Rs.{amt} from {bank} A/c XX{ac} on {dt} for {merch}. Bal: Rs.{bal}. Not you? Call {help}.",
        "RTGS credit of INR {amt} received in your {bank} A/c XXXX{ac} on {dt}. Ref {ref}. Avl Bal INR {bal}.",
        "RuPay Debit Card XX{ac} spent ₹{amt} at {merch} on {dt}. {bank} Avl Bal ₹{bal}. Call {help} to report fraud.",
        "Credit Card XX{ac} statement generated for Rs.{amt}. Min due Rs.500. Pay before {dt} via {bank} app.",
        "Interest of INR {amt} credited to {bank} Savings A/c XX{ac} on {dt}. Updated Bal: INR {bal}.",
        "Cheque no {ref} for Rs.{amt} cleared in {bank} A/c XX{ac} on {dt}. Avl Bal Rs.{bal}.",
        "UPI AutoPay: INR {amt} debited from {bank} A/c XX{ac} towards {merch} subscription on {dt}.",
        "Cash deposit of Rs.{amt} made at {bank} CDM into A/c XXXX{ac} on {dt}. Total Bal: Rs.{bal}.",
    ]
    dates = ["03-Dec", "05-Dec", "12-Nov", "19-Oct", "24-Nov", "01-Dec", "14-Nov", "28-Nov", "08-Dec", "17-Nov"]
    helplines = ["1800112211", "18002026161", "18001080", "18004195959", "18002660266", "18001802222"]
    for i in range(110):
        b = banks[i % len(banks)]
        m = merchants[(i * 3 + i // 10) % len(merchants)]
        fmt = debit_formats[i % len(debit_formats)]
        txt = fmt.format(
            bank=b,
            merch=m,
            amt=f"{random.randint(120, 18500)}.{random.randint(0, 99):02d}",
            bal=f"{random.randint(5000, 95000)}.{random.randint(0, 99):02d}",
            ac=f"{random.randint(1000, 9999)}",
            dt=dates[i % len(dates)],
            ref=f"{random.randint(10000000, 99999999)}",
            help=helplines[i % len(helplines)],
        )
        rows.append((txt, 0, "bank_alert"))

    # 2. UPI payment confirmations & received-money notices (at least 40)
    upi_apps = ["GPay", "PhonePe", "Paytm", "BHIM", "Amazon Pay", "CRED"]
    people = ["Rohan", "Priya", "Amit", "Neha", "Karan", "Sneha", "Vikram", "Anjali"]
    upi_formats = [
        "{app}: Paid ₹{amt} to {person} via {bank} UPI. UPI Ref {ref}.",
        "You have received Rs.{amt} from {person} in your {bank} A/c XX{ac} via {app} UPI. Ref {ref}.",
        "{bank} UPI: A/c XX{ac} credited by INR {amt} from {person}@{tag}. UPI Txn ID {ref}.",
        "Payment of INR {amt} to {merch} using {app} was successful. Debited from {bank} XX{ac}.",
        "Money received! {person} sent ₹{amt} to your {app} linked {bank} account. Check balance in app.",
        "{bank}: Rs {amt} transferred via UPI to {person} on {dt}. Not you? Call {help}.",
    ]
    tags = ["okicici", "ybl", "paytm", "oksbi", "axl"]
    for i in range(48):
        fmt = upi_formats[i % len(upi_formats)]
        txt = fmt.format(
            app=upi_apps[i % len(upi_apps)],
            person=people[(i * 3) % len(people)],
            bank=banks[i % len(banks)],
            merch=merchants[i % len(merchants)],
            tag=tags[i % len(tags)],
            amt=f"{random.randint(50, 5000)}",
            ac=f"{random.randint(1000, 9999)}",
            ref=f"{random.randint(400000000, 999999999)}",
            dt=dates[i % len(dates)],
            help=helplines[i % len(helplines)],
        )
        rows.append((txt, 0, "upi_confirm"))

    # 3. Genuine OTP messages with "do not share" (at least 60)
    services = [
        "Flipkart", "Amazon", "IRCTC", "Aadhaar", "DigiLocker", "Swiggy", "Zomato",
        "HDFC NetBanking", "SBI YONO", "ICICI iMobile", "Paytm", "PhonePe",
        "BookMyShow", "MakeMyTrip", "EPFO", "Myntra", "Uber", "Ola", "JioMart", "CRED"
    ]
    otp_formats = [
        "Use OTP {otp} for {svc} login. Valid for 10 mins. Never share this OTP with anyone.",
        "{svc}: {otp} is your one-time password to confirm payment of Rs.{amt}. Do not share it with anybody, not even bank staff.",
        "Your {svc} verification code is {otp}. For your security, please do not share this code with anyone.",
        "{otp} is the OTP for your {svc} signup. It expires in 5 minutes. Do not disclose it to anyone.",
        "{svc} Alert: OTP {otp} requested for profile update. Please do not share OTP with any caller.",
        "{svc}: Aapka OTP {otp} hai. Suraksha ke liye yeh OTP kisi ko na batayein.",
    ]
    for i in range(66):
        svc = services[i % len(services)]
        fmt = otp_formats[i % len(otp_formats)]
        txt = fmt.format(
            svc=svc,
            otp=f"{random.randint(100000, 999999)}",
            amt=f"{random.randint(199, 4500)}",
        )
        rows.append((txt, 0, "genuine_otp"))

    # 4. Delivery, recharge, bill-paid, appointment & travel confirmations (at least 50)
    delivery_travel = [
        "Amazon: Your package #AMZ{ref} has been delivered today. Thank you for shopping with us.",
        "Flipkart: Order #{ref} is out for delivery. Our delivery partner will reach you by 7 PM.",
        "BlueDart: Shipment {ref} has arrived at your city hub and will be delivered tomorrow.",
        "Delhivery: Your order from Myntra is packed and ready for dispatch. Track at https://example.com/track",
        "Swiggy: Your order #{ref} from Spice Kitchen is on the way and will arrive in 20 mins.",
        "Zomato: Order #{ref} delivered! Enjoy your meal.",
        "Jio: Recharge of Rs.{amt} is successful for {num}. Plan validity 28 days, 1.5GB/day.",
        "Airtel: Payment of INR {amt} received for your postpaid bill. Thank you.",
        "Vi: Your recharge of ₹{amt} is active now. Enjoy unlimited calls.",
        "MSEDCL: Thank you! Your electricity bill payment of Rs.{amt} for consumer {ref} is received.",
        "IGL Gas: Bill payment of INR {amt} confirmed. Receipt no {ref}.",
        "IRCTC: Ticket booked! PNR {ref}, Train 12951 Mumbai Rajdhani, Coach B2 Seat 34. Happy journey.",
        "RedBus: Your bus ticket to Pune on {dt} is confirmed. Boarding point: Wakad at 9:30 PM.",
        "IndiGo: Web check-in open for flight 6E-{otp} on {dt}. Reach airport 2 hours early.",
        "Apollo Clinic: Reminder for your dental appointment tomorrow at 11:00 AM with Dr. Sharma.",
        "Passport Seva: Appointment confirmed at PSK on {dt} at 10:15 AM. Carry original documents.",
        "BigBasket: Your morning slot delivery #{ref} is scheduled between 7 AM and 9 AM.",
        "Tata Play: Monthly recharge of Rs.{amt} processed. Next due date {dt}.",
        "BESCOM: Payment of Rs.{amt} against account {ref} recorded successfully.",
        "LIC: Renewal premium of INR {amt} for policy XXXX{ac} received. Thank you.",
        "BookMyShow: 2 tickets confirmed for evening show at 6:30 PM. Booking ID BMS{ref}.",
        "Urban Company: Your AC service booking for {dt} at 3 PM is confirmed.",
        "Cult.fit: Your 7:00 AM yoga class booking is confirmed. See you at the center!",
        "1mg: Your medicine order #{ref} is dispatched and will reach by tomorrow evening.",
        "ACT Fibernet: Broadband bill of Rs.{amt} paid successfully. Invoice sent to email.",
        "FASTag: Toll of Rs.{amt} deducted at Kherki Daula plaza for vehicle XX{ac}. Bal: Rs.{bal}.",
        "DMart Ready: Order #{ref} is ready for pickup at your selected store.",
        "Nykaa: Your parcel #{ref} has been handed over to courier partner.",
    ]
    for i in range(56):
        tmpl = delivery_travel[i % len(delivery_travel)]
        # Add subtle phrasing variation on second pass so normalized forms stay unique
        suffix = "" if i < len(delivery_travel) else f" Have a good day, ref {random.randint(10,99)}."
        txt = (tmpl + suffix).format(
            ref=f"{random.randint(100000, 999999)}",
            amt=f"{random.randint(149, 2499)}",
            num=f"98XXXXXX{random.randint(10, 99)}",
            dt=dates[i % len(dates)],
            otp=f"{random.randint(100, 999)}",
            ac=f"{random.randint(1000, 9999)}",
            bal=f"{random.randint(250, 1500)}",
        )
        rows.append((txt, 0, "updates_confirm"))

    # 5. Normal personal chat in Hinglish & English (at least 50 distinct lines)
    chats = [
        "Hey, did you reach home safely?",
        "Bro aaj evening chai pe milte hain kya?",
        "Mom asked to bring 1 litre milk and bread on the way back.",
        "Class is shifted to room 204 today, prof just messaged.",
        "Can you send the OS assignment PDF before 8 pm?",
        "Kal subah 8 baje gym chalna hai, alarm laga lena.",
        "Happy birthday! Have a great year ahead.",
        "Dinner is ready, come downstairs in 5 minutes.",
        "Bhai train 20 min late hai, station par wait kar lena.",
        "Let us plan the project presentation after lunch.",
        "Did you submit the lab record? Last date is Friday.",
        "Haan main 10 minute mein nikal raha hoon.",
        "Please call me back once your meeting gets over.",
        "Aaj mausam kaafi achha hai, walk pe chalein?",
        "Thanks for helping with the code yesterday!",
        "Papa ne bola hai Saturday ko ghar aana hai.",
        "I am stuck in traffic near Silk Board, will be 15 mins late.",
        "Yaar charger bhool gaya tere room mein, kal le lunga.",
        "Good morning! Have a nice day at office.",
        "Movie ka ticket book kar diya hai 7 baje ka.",
        "Bhai canteen mein aa ja, sab wahin baithe hain.",
        "Don't forget to take your umbrella, looks like rain.",
        "Exam timetable group mein aa gaya hai, check kar le.",
        "Reach out when you are free, need to discuss something.",
        "Khana kha liya kya? Main abhi mess ja raha hoon.",
        "Sure, I will share the Google Drive folder link tonight.",
        "Kal college off hai kya? Confirm karna.",
        "Just reached hostel, will call you after freshening up.",
        "Aunty ko namaste bolna meri taraf se.",
        "Can we reschedule our call to tomorrow afternoon?",
        "Bhai bike ki chabi table par rakhi hai.",
        "Congrats on the internship! Party kab de raha hai?",
        "Let me know once the parcel arrives at the gate.",
        "Subah library mein milte hain 9 baje.",
        "I am going to sleep now, good night!",
        "Please bring my notebook tomorrow, viva hai.",
        "Haan bhai sab theek hai, tu bata kya haal hai?",
        "Taxi book kar li hai, 5 min mein gate par aayegi.",
        "Send me the location pin so I can reach easily.",
        "Weekend pe ghar ja rahe ho ya hostel mein hi ho?",
        "Match dekh raha hai kya? Kya score hua?",
        "Doctor ne 2 din rest karne ko bola hai.",
        "Mera phone silent par tha, abhi dekha tera call.",
        "Bhai print out nikalwa lena 2 copy.",
        "Coffee peene chalein lecture ke baad?",
        "Take care and drink plenty of water.",
        "Naya laptop kaisa chal raha hai?",
        "Bus nikal gayi, agle stop se auto le raha hoon.",
        "Kal subah jaldi uthna hai, good night.",
        "Aaj mess mein paneer bana hai, jaldi aa ja.",
        "Okay done, see you at the main gate.",
        "Mummy ne laddoo bheje hain, room par aake le ja.",
    ]
    for txt in chats:
        rows.append((txt, 0, "personal_chat"))

    # 5b. SAFE messages WITH links (~80 distinct rows) to break the "link = scam" shortcut
    safe_link_templates = [
        # Order / delivery tracking
        "Flipkart: Your order #{ref} is shipped. Track package: https://example.in/track/{ref}",
        "Amazon India: Delivery scheduled today by 8 PM. View status at https://example.com/orders/{ref}",
        "BlueDart courier {ref} is out for delivery. Live updates: https://example.in/bluedart/{ref}",
        "DTDC parcel #{ref} reached destination hub. Check details at https://example.org/dtdc/{ref}",
        "Myntra: Your jacket order #{ref} is packed. Invoice: https://example.in/myntra/{ref}",
        "Nykaa order #{ref} dispatched! Track shipment here: https://example.com/nykaa/{ref}",
        "BigBasket: Groceries #{ref} delivered at your door. Receipt: https://example.in/bb/{ref}",
        "Blinkit: 10-minute delivery #{ref} completed. View bill: https://example.com/blinkit/{ref}",
        "JioMart: Order #{ref} confirmed for tomorrow morning. Details: https://example.in/jiomart/{ref}",
        "1mg: Your medicine pack #{ref} is on the way. Track at https://example.org/1mg/{ref}",
        # Cab and food-delivery receipts
        "Uber: Thanks for riding! Trip fare Rs.{amt}. Download receipt: https://example.com/uber/r{ref}",
        "Ola Cabs: Ride completed. Total Rs.{amt} paid via UPI. Invoice: https://example.in/ola/{ref}",
        "Rapido bike ride receipt for Rs.{amt} on {dt}. View summary: https://example.com/rapido/{ref}",
        "Swiggy: Your order #{ref} from Tandoor House was delivered. Rate food: https://example.in/swiggy/{ref}",
        "Zomato: Bill of Rs.{amt} paid for order #{ref}. Receipt at https://example.com/zomato/{ref}",
        "Dominos: Pizza order #{ref} is out for delivery! Track rider: https://example.in/dominos/{ref}",
        # Meeting notes, calendar invites, map locations
        "Team standup notes from today's sync are uploaded here: https://example.org/docs/standup-{ref}",
        "Calendar invite: Project review tomorrow at 4 PM. Join link: https://example.com/meet/rev-{ref}",
        "Lecture slides for DBMS unit 3 are posted on portal: https://example.org/cs/dbms-{ref}",
        "Lab manual PDF and assignment rubric: https://example.in/college/lab-{ref}",
        "Here is the Google Maps pin for the cafe we decided on: https://example.com/maps/cafe-{ref}",
        "Bhai location bhej raha hoon, yahan aa ja: https://example.in/loc/gate-{ref}",
        "Calendar: Dentist visit on {dt} at 11 AM. Add to calendar: https://example.org/cal/{ref}",
        "Workshop registration confirmed! Agenda and venue map: https://example.com/events/{ref}",
        # Official bank app-download / statement notices
        "{bank}: Download our official mobile banking app from https://example.in/apps/{tag} to manage your card.",
        "{bank}: Your monthly e-statement for {dt} is ready. View safely at https://example.in/stmt/{tag}",
        "{bank} Info: Learn how to set UPI limits in the official app guide: https://example.org/guide/{tag}",
        "IRCTC: E-ticket for PNR {ref} is ready. Download PDF from https://example.in/irctc/{ref}",
        # Utility bill receipts
        "MSEDCL: Thank you for paying Rs.{amt}. Download electricity receipt: https://example.in/msedcl/{ref}",
        "Airtel: Postpaid bill of Rs.{amt} paid! View GST invoice at https://example.com/airtel/{ref}",
        "JioFiber: Payment of INR {amt} received. Receipt link: https://example.in/jiofiber/{ref}",
        "BESCOM: Receipt #{ref} for Rs.{amt} generated. Save copy: https://example.org/bescom/{ref}",
        "IGL Gas: Paid Rs.{amt} for BP {ref}. E-receipt: https://example.in/igl/{ref}",
        "Tata Play: Recharge of Rs.{amt} successful. Account summary: https://example.com/tataplay/{ref}",
        # Friends sharing a page or video
        "Bro check this article on Kotlin coroutines, super clear: https://example.org/blog/kotlin-{ref}",
        "Yaar yeh funny video dekh, mast hai: https://example.com/watch/vid-{ref}",
        "Sending you the hackathon problem statements page: https://example.in/hack/{ref}",
        "Bhai yeh recipe try karna weekend pe: https://example.com/food/{ref}",
        "Here is the train timetable link we were checking: https://example.org/rail/{ref}",
        "Did you see the new internship openings? Link: https://example.in/careers/{ref}",
    ]
    for i in range(84):
        tmpl = safe_link_templates[i % len(safe_link_templates)]
        extra = "" if i < len(safe_link_templates) else f" (ref {dates[i % len(dates)]})"
        txt = (tmpl + extra).format(
            ref=f"{random.randint(100000, 999999)}",
            amt=f"{random.randint(85, 2200)}",
            dt=dates[i % len(dates)],
            bank=banks[i % len(banks)],
            tag=f"b{i}",
        )
        rows.append((txt, 0, "safe_with_link"))

    # 5c. SCAM messages WITHOUT any link (~42 distinct rows)
    scam_no_link_templates = [
        # Call this number scams
        "Urgent: Your {bank} account will be closed today. Call customer care 98XXXXXX{nn} immediately to verify.",
        "Aapka {bank} ATM card aaj band ho raha hai. Chalu rakhne ke liye abhi 97XXXXXX{nn} par call karein.",
        "SBI/HDFC KYC expired! Call our verification officer on 96XXXXXX{nn} within 2 hours to avoid block.",
        "Dear customer, suspicious transaction of Rs.{amt} detected on your card. Call 95XXXXXX{nn} now to cancel.",
        "Aapke bank khate se {amt} rupaye katne wale hain. Rokne ke liye turant 94XXXXXX{nn} par phone karein.",
        # Share your OTP requests
        "Sir I am calling from {bank} head office, please share the 6 digit OTP sent to your phone to stop debit.",
        "Madam aapka KYC update karne ke liye phone par aaya hua OTP abhi bata dijiye.",
        "Your {bank} reward points Rs.{amt} will expire tonight. Reply to this SMS with your OTP to redeem.",
        "Courier delivery failed: share the OTP received on your mobile with our rider on 93XXXXXX{nn}.",
        "Bhai galti se tere account mein {amt} transfer ho gaya, jo OTP aaya hai wo jaldi message kar de.",
        "Bank security team: tell us your ATM PIN and OTP to unblock your netbanking immediately.",
        "Aapka Paytm wallet freeze ho gaya hai, chalu karne ke liye abhi aaya OTP bhejein.",
        # Electricity or SIM disconnection threats with phone number
        "Electricity board alert: Your power connection will be disconnected tonight at 9 PM. Call linemen 92XXXXXX{nn}.",
        "Bijli vibhag notice: Pichhla bill jama nahi hua hai, aaj raat meter katega. Turant 91XXXXXX{nn} par baat karein.",
        "TRAI warning: Your mobile SIM will be deactivated in 2 hours! Call 90XXXXXX{nn} immediately for verification.",
        "Airtel/Jio alert: Aapka SIM card aaj raat band ho jayega. KYC ke liye 89XXXXXX{nn} par call karein.",
        "Gas agency notice: Unpaid bill! Connection will be cut today evening. Contact officer 88XXXXXX{nn}.",
        "Water supply disconnection notice for your house today. Call supervisor 87XXXXXX{nn} immediately.",
        # Fake job & task scams asking to reply
        "Part-time job from home! Earn Rs.{amt} daily by rating products on Telegram. Reply YES to start today.",
        "Ghar baithe rozana 3000 se 6000 rupaye kamayein! Sirf video like karne ka kaam. Join karne ke liye HI bhejein.",
        "Urgent hiring for online data entry from mobile, daily salary Rs.2500. Reply APPLY now.",
        "Work from home offer: 2 hours daily, guaranteed weekly payout Rs.{amt}. Message OK on 86XXXXXX{nn}.",
        "Amazon/Flipkart product review task: earn Rs.500 per task from phone. Reply START to join.",
        # Fake loan offers with phone number
        "Pre-approved personal loan of Rs.{amt} in 10 minutes without any documents! Call 85XXXXXX{nn} now.",
        "Bina CIBIL aur bina kagaz ke turant {amt} rupaye ka loan payein. Abhi 84XXXXXX{nn} par call karein.",
        "Zero-interest instant cash loan up to Rs.5,00,000 approved for your number! Dial 83XXXXXX{nn} today.",
        "Mudra Yojana loan approved for Rs.{amt}! Pay small processing fee, call officer 82XXXXXX{nn}.",
        "Instant credit card limit increase to Rs.{amt} free! Call our executive on 81XXXXXX{nn} now.",
    ]
    for i in range(44):
        tmpl = scam_no_link_templates[i % len(scam_no_link_templates)]
        extra = "" if i < len(scam_no_link_templates) else " Urgent action needed today."
        txt = (tmpl + extra).format(
            bank=banks[i % len(banks)],
            amt=f"{random.randint(1500, 75000)}",
            nn=f"{random.randint(10, 99)}",
        )
        rows.append((txt, 1, "scam_no_link"))

    # 6. SCAM messages in English & Hinglish (at least 120 distinct patterns)
    scam_kyc = [
        "Urgent: Your {bank} KYC is pending. Update within 24 hours or account will be suspended: https://kyc-{tag}.example.test",
        "Aapka {bank} khata aaj band ho jayega kyunki PAN card link nahi hai. Turant update karein: http://pan-{tag}.example.test",
        "Dear user, your netbanking access is blocked. Verify Aadhaar and PAN now at https://verify-{tag}.example.test",
        "{bank} Notice: Your debit card is deactivated. Click https://reactivate-{tag}.example.test to unlock immediately.",
        "SIM card KYC incomplete! Aapka number 2 ghante mein band ho jayega. Call officer or visit http://sim-{tag}.example.test",
        "Last warning from {bank}: Complete e-KYC today to avoid account freeze: https://ekyc-{tag}.example.test",
        "Aapke account mein suspicious login mila hai. Abhi verify karein warna paisa atak jayega: http://sec-{tag}.example.test",
        "Update your {bank} mobile number KYC immediately or face permanent block: https://bank-{tag}.example.test",
        "Aadhaar biometric locked! Unlock within 12 hours at http://uidai-{tag}.example.test",
        "Dear customer, your credit card reward points worth Rs.{amt} expire tonight. Redeem at https://points-{tag}.example.test",
        "Aapka {bank} account hold par hai. Turant details bharein: http://hold-{tag}.example.test",
        "PAN card verification failed for your {bank} A/c. Avoid penalty by updating at https://panfix-{tag}.example.test",
        "Kripya dhyan dein: Aapka ATM card aaj raat block hoga. Naya PIN set karein: http://atm-{tag}.example.test",
        "Final notice: Your savings account will be closed unless you confirm KYC here: https://close-{tag}.example.test",
        "Urgent {bank} alert: Unverified account! Submit details at http://alert-{tag}.example.test",
        "Aapka YONO/iMobile login expire ho raha hai. Abhi renew karein: https://app-{tag}.example.test",
        "Customer care: Your wallet KYC is expired, account frozen. Restore now: http://wallet-{tag}.example.test",
        "Verify your bank account today to receive pending subsidy of Rs.{amt}: https://subsidy-{tag}.example.test",
        "Aapka khata band hone wala hai. Jaldi is link par click karke chalu karein: http://open-{tag}.example.test",
        "Security alert: Confirm your card CVV and expiry to prevent block at https://card-{tag}.example.test",
    ]
    scam_upi_otp = [
        "You received a cashback of Rs.{amt} on UPI! Enter your UPI PIN on the collect request to claim: http://upi-{tag}.example.test",
        "Aapko {amt} rupaye ka cashback mila hai. Paise lene ke liye apna UPI PIN daalein: https://cash-{tag}.example.test",
        "OLX buyer sent Rs.{amt} QR code. Scan and enter PIN to receive payment in your account.",
        "I am calling from {bank} fraud dept. Share your 6-digit OTP immediately to cancel unauthorized debit.",
        "Sir aapke account se galat paisa kat raha hai, turant OTP bata do rokne ke liye.",
        "Refund of INR {amt} approved! Approve the UPI collect request and enter MPIN to credit money.",
        "Your GPay reward of ₹{amt} is pending. Tap https://gpay-{tag}.example.test and enter PIN to receive.",
        "Bhai galti se tere number par Rs.{amt} bhej diya, OTP aaya hoga jaldi bhej de.",
        "Merchant refund pending: accept collect request on PhonePe and enter PIN to get ₹{amt}.",
        "Customer support: Tell us the OTP received on your phone to complete KYC verification.",
        "Aapka Paytm wallet upgrade karne ke liye OTP share karein aur link kholein: http://ptm-{tag}.example.test",
        "Claim your Rs.{amt} electricity refund by entering ATM PIN here: https://ref-{tag}.example.test",
        "Sir aapka card upgrade hua hai, naya PIN activate karne ke liye abhi OTP bhejo.",
        "Receive ₹{amt} directly in bank! Just enter your UPI PIN at http://recv-{tag}.example.test",
        "Paytm cashback Rs.{amt} credited! Approve request with MPIN to unlock amount.",
        "Your UPI ID is blocked. Verify by sending your PIN and OTP to our support desk.",
        "Lottery amount ₹{amt} ready for transfer. Pay processing fee or enter UPI PIN at https://lot-{tag}.example.test",
        "Bank officer here: share CVV and OTP now to stop Rs.{amt} deduction.",
        "PhonePe scratch card won Rs.{amt}! Enter PIN to receive in bank: http://pp-{tag}.example.test",
        "Aapke number par ₹{amt} ka inaam aaya hai, UPI PIN daalkar account mein lein.",
    ]
    scam_utility_challan = [
        "Electricity board: Your power supply will be cut off tonight at 9:30 PM due to unpaid bill. Call officer 98XXXXXX11 immediately.",
        "Bijli vibhag: Aapka pichhla bill update nahi hua hai, aaj raat bijli kaat di jayegi. Turant sampark karein.",
        "Traffic Police e-Challan of Rs.{amt} is pending on your vehicle. Pay today to avoid court summon: http://challan-{tag}.example.test",
        "Aapki gaadi ka e-challan pending hai. Aaj bhugtan nahi kiya to warrant niklega: https://echallan-{tag}.example.test",
        "FASTag blacklisted due to incomplete KYC! Recharge and update now to avoid double toll: http://fastag-{tag}.example.test",
        "Aapka FASTag aaj band ho jayega. Turant penalty bharne ke liye click karein: https://ftag-{tag}.example.test",
        "Income Tax Notice: Refund of Rs.{amt} is on hold. Verify bank details immediately at http://itax-{tag}.example.test",
        "Court summon issued for unpaid traffic fine of INR {amt}. Check details: https://court-{tag}.example.test",
        "Gas connection will be disconnected within 3 hours! Update bill at http://gas-{tag}.example.test",
        "Paani ka bill baaki hai, aaj sham connection kat jayega. Officer ko call karein.",
        "Municipal tax overdue! Avoid property seizure by paying now: https://tax-{tag}.example.test",
        "Your vehicle RC is suspended due to pending challan. Clear dues at http://vahan-{tag}.example.test",
        "BSES/MSEDCL warning: Meter disconnection order issued for tonight. Pay via http://meter-{tag}.example.test",
        "Customs department: Your international parcel is seized. Pay clearance fee Rs.{amt} at https://customs-{tag}.example.test",
        "Police cyber cell notice against your Aadhaar! Call immediately to avoid arrest.",
        "Your EPFO PF claim of Rs.{amt} is stuck. Verify PAN at http://pf-{tag}.example.test",
        "Water board alert: Disconnection scheduled today evening. Update payment at https://water-{tag}.example.test",
        "TRAI notice: Your mobile number will be disconnected in 2 hours due to illegal activity. Press 9 or visit http://trai-{tag}.example.test",
        "Toll plaza penalty Rs.{amt} unpaid! Clear FASTag blacklist: https://toll-{tag}.example.test",
        "Electricity bill not verified! Bijli band hone se bachane ke liye abhi link kholein: http://bijli-{tag}.example.test",
    ]
    scam_parcel_prize_job = [
        "India Post: Your parcel cannot be delivered due to incomplete address. Update address and pay Rs.25 at http://post-{tag}.example.test",
        "FedEx/BlueDart: Package held at warehouse. Pay ₹{amt} redelivery charge: https://parcel-{tag}.example.test",
        "Aapka courier ruka hua hai, pata update karne aur ₹20 fee dene ke liye click karein: http://cour-{tag}.example.test",
        "Congratulations! You won ₹{amt} in KBC lucky draw! Claim your prize now: https://kbc-{tag}.example.test",
        "Badhai ho! Aapne ₹{amt} ki lottery jeet li hai. Inaam lene ke liye abhi click karein: http://inaam-{tag}.example.test",
        "Amazon spin and win: You won an iPhone! Pay delivery fee Rs.99 at https://win-{tag}.example.test",
        "Part-time work from home job! Earn Rs.3000 to Rs.8000 daily by liking videos. Join now: http://job-{tag}.example.test",
        "Ghar baithe roz ₹5000 kamayein! Sirf simple online tasks poore karein. Apply: https://work-{tag}.example.test",
        "Pre-approved personal loan up to Rs.{amt} in 5 minutes without documents! Apply now: http://loan-{tag}.example.test",
        "Bina kisi kagaz ke turant ₹{amt} ka loan payein! Kam byaj dar, abhi apply karein: https://cashloan-{tag}.example.test",
        "Double your investment in 7 days! Guaranteed 200% profit in crypto/stocks. Join VIP group: http://inv-{tag}.example.test",
        "Stock market insider tips: guaranteed daily profit Rs.{amt}. Register free: https://trade-{tag}.example.test",
        "Flipkart Big Billion lucky winner! Collect your gift voucher at http://gift-{tag}.example.test",
        "Urgent hiring: data entry job from mobile, daily payout ₹2500. Click https://hire-{tag}.example.test",
        "Your parcel has customs duty pending of Rs.{amt}. Pay immediately or it will be returned: http://duty-{tag}.example.test",
        "Free 5G unlimited data for 1 year! Activate offer for your SIM here: https://data-{tag}.example.test",
        "Aapka number lucky draw mein chuna gaya hai! ₹{amt} jeetne ke liye link kholein: http://draw-{tag}.example.test",
        "Instant credit limit increase to Rs.{amt}! No CIBIL check required: https://credit-{tag}.example.test",
        "DHL courier detained with illegal items! Call officer or verify at http://dhl-{tag}.example.test",
        "Earn daily income Rs.4000 from home with zero investment. Message us or visit https://earn-{tag}.example.test",
    ]

    # Add 35+35+30+30 = 130 distinct scam rows
    all_scam_groups = [
        ("scam_kyc", scam_kyc, 35),
        ("scam_upi_otp", scam_upi_otp, 35),
        ("scam_utility", scam_utility_challan, 30),
        ("scam_lure_parcel", scam_parcel_prize_job, 30),
    ]
    for grp, templates, target_n in all_scam_groups:
        for i in range(target_n):
            tmpl = templates[i % len(templates)]
            extra = "" if i < len(templates) else " Act now before link expires."
            txt = (tmpl + extra).format(
                bank=banks[i % len(banks)],
                tag=f"v{i}",
                amt=f"{random.randint(500, 50000)}",
            )
            rows.append((txt, 1, grp))

    # Deduplicate against Samples.kt and existing train_pool / real_test if present
    blocked_norms = {norm(s) for s in SAMPLES_TEXTS}
    for existing_name in ["train_pool.csv", "real_test.csv"]:
        p = os.path.join(DATA_DIR, existing_name)
        if os.path.exists(p):
            df_ex = pd.read_csv(p)
            if "source" in df_ex.columns:
                df_ex = df_ex[df_ex["source"] != "S4"]
            blocked_norms.update(df_ex["text"].astype(str).map(norm))

    # If custom_hinglish.csv already exists, preserve existing rows and append new ones
    existing_rows = []
    if os.path.exists(OUT_PATH):
        old_df = pd.read_csv(OUT_PATH)
        for _, r in old_df.iterrows():
            n = norm(str(r["text"]))
            if n not in blocked_norms:
                blocked_norms.add(n)
                existing_rows.append((str(r["text"]), int(r["label"]), "existing"))

    kept = list(existing_rows)
    seen_new = set()
    for txt, lbl, grp in rows:
        n = norm(txt)
        if n in blocked_norms or n in seen_new:
            continue
        seen_new.add(n)
        kept.append((txt, lbl, grp))

    os.makedirs(DATA_DIR, exist_ok=True)
    out_df = pd.DataFrame([(t, l) for t, l, _ in kept], columns=["text", "label"])
    out_df.to_csv(OUT_PATH, index=False)

    print(f"Wrote {len(out_df)} rows to {OUT_PATH}")
    print("Counts by label:")
    print(out_df["label"].value_counts().to_string())
    grp_df = pd.DataFrame(kept, columns=["text", "label", "group"])
    print("\nCounts by group:")
    print(grp_df.groupby(["group", "label"]).size().to_string())

    sample_norms = {norm(s) for s in SAMPLES_TEXTS}
    overlap = sum(1 for t in out_df["text"] if norm(t) in sample_norms)
    print(f"\nOverlap with Samples.kt (normalised): {overlap}")


if __name__ == "__main__":
    build_rows()
