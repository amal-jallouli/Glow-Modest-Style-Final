
from http.server import BaseHTTPRequestHandler, HTTPServer
import json


class ProfileHandler(BaseHTTPRequestHandler):

    def do_GET(self):
        response = {
            "service": "profile-service",
            "status": "success",
            "message": "Request received successfully through API Gateway",
            "path": self.path
        }

        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps(response).encode("utf-8"))


server = HTTPServer(("localhost", 8081), ProfileHandler)

print("Profile mock service running on http://localhost:8081")

server.serve_forever()
