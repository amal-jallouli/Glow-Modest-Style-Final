from http.server import BaseHTTPRequestHandler, HTTPServer
import json


class PlannerHandler(BaseHTTPRequestHandler):

    def do_GET(self):
        response = {
            "service": "planner-service",
            "status": "success",
            "message": "Planner request received successfully",
            "path": self.path
        }

        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps(response).encode("utf-8"))


server = HTTPServer(("localhost", 8084), PlannerHandler)

print("Planner mock service running on http://localhost:8084")

server.serve_forever()
