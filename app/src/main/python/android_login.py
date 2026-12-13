
import json
import requests


def login(email, password, api_key):
    url = (
        "https://identitytoolkit.googleapis.com/v1/"
        f"accounts:signInWithPassword?key={api_key}"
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
            return json.dumps({
                "success": False,
                "message": data.get("error", {}).get(
                    "message", "Login failed"
                )
            })

        return json.dumps({
            "success": True,
            "uid": data["localId"],
            "id_token": data["idToken"],
            "refresh_token": data["refreshToken"]
        })

    except requests.RequestException:
        return json.dumps({
            "success": False,
            "message": "Could not connect to Firebase"
        })
