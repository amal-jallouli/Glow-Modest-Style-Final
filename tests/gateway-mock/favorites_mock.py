from http.server import BaseHTTPRequestHandler, HTTPServer
import json


class FavoritesHandler(BaseHTTPRequestHandler):

    def do_GET(self):
        response = {
            "service": "favorites-service",
            "status": "success",
            "message": "Favorites request received successfully",
            "path": self.path
        }

        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()

        self.wfile.write(json.dumps(response).encode("utf-8"))


server = HTTPServer(("localhost", 8083), FavoritesHandler)

print("Favorites mock service running on http://localhost:8083")

server.serve_forever()