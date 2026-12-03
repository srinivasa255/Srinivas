#!/usr/bin/env python3
"""Local, stateful API fixture for the safe JMeter demo workload."""

import json
import os
import re
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse


class DemoApiHandler(BaseHTTPRequestHandler):
    users = {}
    posts = {}
    next_post_id = 100
    lock = threading.Lock()

    def log_message(self, format_string, *args):
        return

    def send_json(self, status, payload):
        body = json.dumps(payload, separators=(",", ":")).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def read_json(self):
        try:
            length = int(self.headers.get("Content-Length", "0"))
            return json.loads(self.rfile.read(length) or b"{}")
        except (ValueError, json.JSONDecodeError):
            return None

    def is_authenticated(self):
        return self.headers.get("Authorization") == "Bearer demo-token"

    def do_GET(self):
        parsed = urlparse(self.path)
        if parsed.path == "/health":
            self.send_json(200, {"status": "ok"})
        elif parsed.path == "/auth/me":
            if not self.is_authenticated():
                self.send_json(401, {"message": "Unauthorized"})
            else:
                self.send_json(200, {
                    "id": 1,
                    "username": "demo-user",
                    "firstName": "Demo",
                    "lastName": "User",
                })
        elif parsed.path == "/products/search":
            query = parse_qs(parsed.query).get("q", [""])[0]
            self.send_json(200, {
                "products": [{"id": 1, "title": f"Demo {query} phone", "price": 499}],
                "total": 1,
                "skip": 0,
                "limit": 10,
            })
        elif parsed.path == "/products":
            self.send_json(200, {
                "products": [{"id": 1, "title": "Demo phone", "price": 499}],
                "total": 1,
                "skip": 0,
                "limit": 10,
            })
        elif parsed.path == "/posts":
            self.send_json(200, {
                "posts": [{"id": 1, "title": "Seed demo post", "body": "Fixture record", "userId": 1}],
                "total": 1,
                "skip": 0,
                "limit": 10,
            })
        else:
            match = re.fullmatch(r"/posts/(\d+)", parsed.path)
            if match:
                with self.lock:
                    post = self.posts.get(int(match.group(1)))
                    if post is not None:
                        self.send_json(200, dict(post))
                        return
                self.send_json(404, {"message": "Post not found"})
            else:
                self.send_json(404, {"message": "Route not found"})

    def do_POST(self):
        if self.path == "/auth/login":
            credentials = self.read_json()
            if credentials is None:
                self.send_json(400, {"message": "Invalid JSON"})
            elif credentials.get("username") == "demo-user" and credentials.get("password") == "demo-password":
                self.send_json(200, {"accessToken": "demo-token", "id": 1, "username": "demo-user"})
            else:
                self.send_json(400, {"message": "Invalid credentials"})
        elif self.path == "/posts/add":
            payload = self.read_json()
            if not isinstance(payload, dict):
                self.send_json(400, {"message": "Invalid JSON"})
                return
            with self.lock:
                type(self).next_post_id += 1
                post = {"id": type(self).next_post_id, **payload}
                self.posts[post["id"]] = post
            self.send_json(201, post)
        else:
            self.send_json(404, {"message": "Route not found"})

    def do_PUT(self):
        match = re.fullmatch(r"/posts/(\d+)", urlparse(self.path).path)
        payload = self.read_json()
        if not match:
            self.send_json(404, {"message": "Route not found"})
            return
        if not isinstance(payload, dict):
            self.send_json(400, {"message": "Invalid JSON"})
            return
        with self.lock:
            post = self.posts.get(int(match.group(1)))
            if post is None:
                self.send_json(404, {"message": "Post not found"})
                return
            post.update(payload)
            self.send_json(200, dict(post))

    def do_DELETE(self):
        match = re.fullmatch(r"/posts/(\d+)", urlparse(self.path).path)
        if not match:
            self.send_json(404, {"message": "Route not found"})
            return
        with self.lock:
            post = self.posts.pop(int(match.group(1)), None)
        if post is None:
            self.send_json(404, {"message": "Post not found"})
        else:
            self.send_json(200, {**post, "isDeleted": True})


def main():
    host = os.environ.get("PERF_DEMO_HOST", "127.0.0.1")
    port = int(os.environ.get("PERF_DEMO_PORT", "8089"))
    server = ThreadingHTTPServer((host, port), DemoApiHandler)
    print(f"Local performance demo API listening on http://{host}:{port}", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
