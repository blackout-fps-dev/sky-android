import json, http.server, socketserver
STATE = {'n': 0}
ACTIONS = [
    {"action": "open_app", "name": "settings"},
    {"action": "scroll", "direction": "down"},
    {"action": "media", "command": "pause"},
    {"action": "search", "query": "capital of Egypt"},
    {"action": "answer", "text": "تم، فتحت الإعدادات ونزلت لتحت"},
]
class H(http.server.BaseHTTPRequestHandler):
    def do_POST(self):
        n = int(self.headers.get('Content-Length', 0))
        self.rfile.read(n)
        i = min(STATE['n'], len(ACTIONS) - 1)
        STATE['n'] += 1
        body = json.dumps({"choices": [{"message": {"content": json.dumps(ACTIONS[i], ensure_ascii=False)}}]}).encode()
        self.send_response(200)
        self.send_header('Content-Type', 'application/json')
        self.send_header('Content-Length', str(len(body)))
        self.end_headers()
        self.wfile.write(body)
    def log_message(self, *a):
        pass
socketserver.TCPServer.allow_reuse_address = True
socketserver.TCPServer(('127.0.0.1', 8080), H).serve_forever()
