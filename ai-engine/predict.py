
import joblib

model = joblib.load("models/scam_detector.joblib")

def detect_scam(message):

    prediction = model.predict([message])[0]

    if prediction == "scam":
        return {
            "classification": "SCAM",
            "recommendation": "Do not interact with this message."
        }

    return {
        "classification": "LEGITIMATE",
        "recommendation": "No scam detected by the model."
    }


while True:

    message = input("\nEnter a message (type exit to quit): ")

    if message.lower() == "exit":
        break

    result = detect_scam(message)

    print("\nClassification:", result["classification"])
    print("Recommendation:", result["recommendation"])
