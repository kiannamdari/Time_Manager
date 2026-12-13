import json
import requests
from getpass import getpass
from datetime import datetime, timezone
from firebase_config import get_database
from firebase_admin import auth
from pathlib import Path
from datetime import date

BASE_DIR = Path(__file__).resolve().parent

CONFIG_PATH = BASE_DIR / "google-services.json"

with open(CONFIG_PATH, "r") as file:
    config = json.load(file)

API_KEY = config["client"][0]["api_key"][0]["current_key"]

# Your Firebase users' UIDs
EMPLOYER_UID = "CPiOlcW7wdZbA4dkoB00HkKfWez2"
OWNER_UID = "5sKvhxVJxZUl4viaGeIG8y3OZQw2"

# date
date = date.today()

def login_user(email, password):
    global API_KEY
    if not email or not password:
        return {
            "success": False,
            "message": "Email and password are required"
        }

    if not API_KEY:
        return {
            "success": False,
            "message": "Firebase API key is missing"
        }

    url = (
        "https://identitytoolkit.googleapis.com/v1/"
        f"accounts:signInWithPassword?key={API_KEY}"
    )

    try:
        response = requests.post(
            url,
            json={
                "email": email,
                "password": password,
                "returnSecureToken": True
            },
            timeout=15
        )

        data = response.json()

        # Firebase rejects incorrect credentials here.
        if response.status_code != 200:
            error = data.get("error", {}).get("message", "Login failed")

            return {
                "success": False,
                "message": error
            }

        id_token = data.get("idToken")

        if not id_token:
            return {
                "success": False,
                "message": "Firebase did not return an ID token"
            }

        user = verify_user_token(id_token)

        if user is None:
            return {
                "success": False,
                "message": "User is not authorized"
            }

        return {
            "success": True,
            "uid": user["uid"],
            "role": user["role"],
            "id_token": id_token
        }

    except requests.RequestException:
        return {
            "success": False,
            "message": "Could not connect to Firebase"
        }

    except ValueError:
        return {
            "success": False,
            "message": "Invalid Firebase response"
        }



def verify_user_token(id_token):
    try:
        decoded_token = auth.verify_id_token(id_token)

        uid = decoded_token["uid"]

        if uid == EMPLOYER_UID:
            return {
                "uid": uid,
                "role": "employer"
            }

        if uid == OWNER_UID:
            return {
                "uid": uid,
                "role": "owner"
            }

        return None

    except Exception:
        return None


def update_work_time(id_token, total_minutes):
    user = verify_user_token(id_token)

    if user is None:
        return False

    if not isinstance(total_minutes, int) or total_minutes < 0:
        return False

    database = get_database()

    database.child("worktime").set({
        "totalminutes": total_minutes,
        "updatedby": user["role"],
    })

    return True

def main():
# fetch data for add new worktime to before worktime

    database = get_database()
    time_stored = database.child("worktime").child("totalminutes").get()

# program start

    print(date)
    email = input("Email: ")
    password = getpass("Password: ")

    result = login_user(email, password)

    if not result["success"]:
        print(f"authentication faild : {result["message"]}")
        return

    print("login successfuly")


    role = result["role"]
    print(f"logedin by {role}")

    if role == "employer":
        new_minutes = int(input("enter worktime:"))
        total_minutes = time_stored + new_minutes
        success = update_work_time(
            result["id_token"],
            total_minutes
        )
        if success:
            print("updated successfuly")
        else:
            print("could not update worktime")

    else:
        worked_time = (input("are you want to enter money and clear the time(yes/no):"))
        if worked_time == "yes":
            worked_time = 0
            success = update_work_time(
                result["id_token"],
                worked_time
            )
            if success:
                print("updated successfuly")
            else:
                print("could not update worktime")
        else:
            return



if __name__ == "__main__":
    main()
