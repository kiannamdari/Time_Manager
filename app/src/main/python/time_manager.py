import json
import requests
from datetime import datetime, timezone
from datetime import date
from pathlib import Path
from getpass import getpass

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

        if response.status_code != 200:
            error = data.get("error", {}).get(
                "message", "Login failed"
            )
            return {
                "success": False,
                "message": error
            }

        id_token = data.get("idToken")
        uid = data.get("localId")

        if not id_token or not uid:
            return {
                "success": False,
                "message": "Firebase did not return user information"
            }

        if uid == EMPLOYER_UID:
            role = "employer"
        elif uid == OWNER_UID:
            role = "owner"
        else:
            return {
                "success": False,
                "message": "User is not authorized"
            }

        return {
            "success": True,
            "uid": uid,
            "role": role,
            "id_token": id_token
        }

    except requests.RequestException as error:
        return {
            "success": False,
            "message": str(error)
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


def read_work_time(id_token):
    url = "https://time-manager-1034a-default-rtdb.firebaseio.com/" + "worktime.json"

    try:
        response = requests.get(
            url,
            params={"auth": id_token},
            timeout=15
        )

        if response.status_code != 200:
            return json.dumps({
                "success": False,
                "message": response.text
            })

        data = response.json()

        total_hours = 0 if data is None else int(data.get("totalhours", 0))

        return json.dumps({
            "success": True,
            "totalhours": total_hours
        })

    except requests.RequestException as error:
        return json.dumps({
            "success": False,
            "message": str(error)
        })

    except (ValueError, TypeError):
        return json.dumps({
            "success": False,
            "message": "Invalid work-time data"
        })


def add_one_hour(id_token):
    url = "https://time-manager-1034a-default-rtdb.firebaseio.com/" + "worktime.json"

    try:
        # Read current hours
        response = requests.get(
            url,
            params={"auth": id_token},
            timeout=15
        )

        if response.status_code != 200:
            return json.dumps({
                "success": False,
                "message": response.text
            })

        data = response.json()

        old_hours = 0 if data is None else int(data.get("totalhours", 0))

        # Add one hour
        new_hours = old_hours + 1

        # Save updated hours
        update_response = requests.put(
            url,
            params={"auth": id_token},
            json={
                "totalhours": new_hours,
                "updatedby": "employer"
            },
            timeout=15
        )

        if update_response.status_code != 200:
            return json.dumps({
                "success": False,
                "message": update_response.text
            })

        return json.dumps({
            "success": True,
            "totalhours": new_hours
        })

    except requests.RequestException as error:
        return json.dumps({
            "success": False,
            "message": str(error)
        })

    except (ValueError, TypeError):
        return json.dumps({
            "success": False,
            "message": "Invalid work-time data"
        })


def clear_work_time(id_token):
    #  owner clear the time and set that to 0
    url = "https://time-manager-1034a-default-rtdb.firebaseio.com/" + "worktime.json"
    result = requests.put(
    url,
    params={"auth": id_token},
    json={
    "totalhours": 0,
    "updatedby": "owner"
    },
    timeout=15
    )

    if result.status_code != 200:
        return json.dumps({
        "success": False,
        "message": response.text})

    return json.dumps({
    "success": True,
    "totalhours": 0})
