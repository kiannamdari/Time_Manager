
from flask import Flask, request, jsonify
from time_manager import verify_user_token

app = Flask(__name__)


@app.route("/verify", methods=["POST"])
def verify():

    auth_header = request.headers.get("Authorization", "")

    if not auth_header.startswith("Bearer "):
        return jsonify({"error": "Missing token"}), 401

    id_token = auth_header.split(" ", 1)[1]

    user = verify_user_token(id_token)

    if user is None:
        return jsonify({"error": "Authentication failed"}), 401

    return jsonify({
        "message": "Authentication successful",
        "uid": user["uid"],
        "role": user["role"]
    }), 200


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000, debug=True)

