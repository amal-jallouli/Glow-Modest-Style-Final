
from http.server import BaseHTTPRequestHandler, HTTPServer
import json


class CatalogHandler(BaseHTTPRequestHandler):

    def do_GET(self):
        response = {
            "service": "catalog-service",
            "status": "success",
            "message": "Catalog request received successfully",
            "path": self.path
        }

        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps(response).encode("utf-8"))


server = HTTPServer(("localhost", 8082), CatalogHandler)

print("Catalog mock service running on http://localhost:8082")

server.serve_forever()
