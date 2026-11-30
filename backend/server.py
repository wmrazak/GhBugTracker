import json
import sqlite3
import time
from pathlib import Path
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse

DATABASE = Path(__file__).with_name("remote_issues.db")


def initialize_database():
    with sqlite3.connect(DATABASE) as connection:
        connection.execute("""
            CREATE TABLE IF NOT EXISTS issues (
                id TEXT PRIMARY KEY,
                payload TEXT NOT NULL
            )
        """)


def get_issues():
    with sqlite3.connect(DATABASE) as connection:
        rows = connection.execute(
            "SELECT payload FROM issues"
        ).fetchall()

    return [json.loads(row[0]) for row in rows]


def get_issue(issue_id):
    with sqlite3.connect(DATABASE) as connection:
        row = connection.execute(
            "SELECT payload FROM issues WHERE id = ?",
            (issue_id,)
        ).fetchone()

    return json.loads(row[0]) if row else None


def save_issue(issue):
    issue["pendingSync"] = False

    with sqlite3.connect(DATABASE) as connection:
        connection.execute("""
            INSERT INTO issues (id, payload)
            VALUES (?, ?)
            ON CONFLICT(id) DO UPDATE SET
            payload = excluded.payload
        """, (issue["id"], json.dumps(issue)))

    return issue


class IssueHandler(BaseHTTPRequestHandler):

    def send_json(self, status, data):
        response = json.dumps(data).encode("utf-8")

        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(response)))
        self.end_headers()
        self.wfile.write(response)

    def read_json(self):
        length = int(self.headers.get("Content-Length", 0))
        return json.loads(self.rfile.read(length))

    def do_GET(self):
        path = urlparse(self.path).path

        if path == "/":
            self.send_json(200, {
                "application": "GhBug Tracker",
                "server": "Running",
                "location": "Tamale, Ghana"
            })

        elif path == "/issues":
            self.send_json(200, get_issues())

        elif path.startswith("/issues/"):
            issue_id = path.split("/")[-1]
            issue = get_issue(issue_id)

            if issue:
                self.send_json(200, issue)
            else:
                self.send_json(404, {
                    "error": "Issue not found"
                })

        else:
            self.send_json(404, {
                "error": "Endpoint not found"
            })

    def handle_save(self, issue_id=None):
        try:
            issue = self.read_json()

            if not isinstance(issue, dict):
                raise ValueError("Invalid issue")

            if issue_id:
                issue["id"] = issue_id

            required = [
                "id", "title", "description",
                "priority", "status", "createdAt"
            ]

            if not all(key in issue for key in required):
                raise ValueError("Missing required fields")

            if not isinstance(issue["title"], str) \
                    or not issue["title"].strip():
                raise ValueError("Issue title is required")

            issue.setdefault("updatedAt", int(time.time() * 1000))
            issue.setdefault("isDeleted", False)
            issue.setdefault("revision", 1)

            result = save_issue(issue)
            self.send_json(200, result)

        except (ValueError, TypeError, KeyError):
            self.send_json(400, {
                "error": "Invalid issue data"
            })

    def do_POST(self):
        if urlparse(self.path).path == "/issues":
            self.handle_save()
        else:
            self.send_json(404, {
                "error": "Endpoint not found"
            })

    def do_PUT(self):
        path = urlparse(self.path).path

        if path.startswith("/issues/"):
            self.handle_save(path.split("/")[-1])
        else:
            self.send_json(404, {
                "error": "Endpoint not found"
            })

    def do_DELETE(self):
        path = urlparse(self.path).path

        if not path.startswith("/issues/"):
            self.send_json(404, {
                "error": "Endpoint not found"
            })
            return

        issue_id = path.split("/")[-1]
        issue = get_issue(issue_id)

        if issue:
            issue["isDeleted"] = True
            issue["updatedAt"] = int(time.time() * 1000)
            issue["revision"] = issue.get("revision", 1) + 1
            save_issue(issue)

        self.send_json(200, {
            "message": "Issue deleted",
            "id": issue_id
        })


if __name__ == "__main__":
    initialize_database()

    server = ThreadingHTTPServer(
        ("127.0.0.1", 8000),
        IssueHandler
    )

    print("===================================")
    print("GhBug Tracker Remote Server")
    print("Tamale Development Team")
    print("Server: http://127.0.0.1:8000")
    print("Status: Running")
    print("===================================")

    server.serve_forever()