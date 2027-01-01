"""Isolated HTTP fixtures for Android backup restore and advisor integration tests.

Run locally and use adb reverse tcp:18756 tcp:18756 on the disposable emulator.
The server restore test starts with sync enabled at http://127.0.0.1:18756/sync
and the synthetic key qa-fixture. No app data is accepted or saved.
"""

from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import time
from urllib.parse import urlsplit

class Handler(BaseHTTPRequestHandler):
    def send_json(self, payload, status=200):
        data = json.dumps(payload, ensure_ascii=False).encode()
        self.send_response(status)
        self.send_header('Content-Type', 'application/json; charset=utf-8')
        self.send_header('Content-Length', str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        if urlsplit(self.path).path != '/sync/download' or self.headers.get('X-API-Key') != 'qa-fixture':
            self.send_json({'error':'Fixture request did not match'}, 403)
            return
        data = {key: [] for key in 'transactions categories sources tags persons assets budgets checks debts fixedExpenses installments notes shoppingItems'.split()}
        data['backupTimestamp'] = int(time.time() * 1000)
        data['sources'] = [{'id':987654,'name':'QA server restore','balance':123456,'colorId':0,'iconId':0,'updatedAt':data['backupTimestamp']}]
        self.send_json(data)

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers['Content-Length'])))
        if (not self.path.endswith('/chat/completions') or self.headers.get('Authorization') != 'Bearer qa-fixture'
            or body.get('model') != 'qa-model' or 'خلاصه ساختگی QA' not in str(body['messages'])):
            self.send_json({'error':'Fixture request did not match'}, 403)
            return
        self.send_json({'id':'qa-advisor','object':'chat.completion','created':int(time.time()),'model':'qa-model',
                        'choices':[{'index':0,'finish_reason':'stop','message':{'role':'assistant','content':'پاسخ آزمایشی سرویس مشاور'}}],
                        'usage':{'prompt_tokens':15,'completion_tokens':7,'total_tokens':22}})

if __name__ == "__main__":
    ThreadingHTTPServer(("127.0.0.1", 18756), Handler).serve_forever()
