from http.server import BaseHTTPRequestHandler, HTTPServer
import json


class PartnerStoreHandler(BaseHTTPRequestHandler):

    def do_GET(self):
        response = {
            "service": "partner-store-service",
            "status": "success",
            "message": "Partner Store request received successfully",
            "path": self.path
        }

        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps(response).encode("utf-8"))


server = HTTPServer(("localhost", 8086), PartnerStoreHandler)

print("Partner Store mock service running on http://localhost:8086")

server.serve_forever()