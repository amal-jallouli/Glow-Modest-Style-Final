from http.server import BaseHTTPRequestHandler, HTTPServer
import json


class RecommendationHandler(BaseHTTPRequestHandler):

    def do_GET(self):
        response = {
            "service": "recommendation-service",
            "status": "success",
            "message": "Recommendation request received successfully",
            "path": self.path
        }

        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps(response).encode("utf-8"))


server = HTTPServer(("localhost", 8085), RecommendationHandler)

print("Recommendation mock service running on http://localhost:8085")

server.serve_forever()