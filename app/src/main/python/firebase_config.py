import firebase_admin
from firebase_admin import credentials, db
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent

cred = credentials.Certificate(
    BASE_DIR / "serviceAccountKey.json"
)

firebase_admin.initialize_app(cred, {
    "databaseURL": "https://time-manager-1034a-default-rtdb.firebaseio.com/"
})

def get_database():
    return db.reference("/")
