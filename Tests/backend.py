import sys,pathlib,threading,ssl,http.client,json,base64,hashlib
from http.server import BaseHTTPRequestHandler,ThreadingHTTPServer
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]/'Source-Code/Backend'))
import server
class Fixture(BaseHTTPRequestHandler):
 def log_message(self,*a):pass
 def do_POST(self):
  assert self.path=='/api/chat'
  o=json.loads(self.rfile.read(int(self.headers['Content-Length'])))
  assert o['model']=='qwen-cpu:latest'
  self.send_response(200);self.end_headers();self.wfile.write(json.dumps(dict(message=o['messages'][-1])).encode())
mock=ThreadingHTTPServer(('127.0.0.1',0),Fixture)
srv=server.create('127.0.0.1',0,server.model_name(),mock.server_port)
for s in (mock,srv):threading.Thread(target=s.serve_forever,daemon=True).start()
assert server.local('192.168.1.5') and not server.local('8.8.8.8')
for key,model,status in [('bad',srv.model,401),(srv.token,'bad',400),(srv.token,srv.model,200)]:
 ctx=ssl.create_default_context(cadata=ssl.get_server_certificate(('127.0.0.1',srv.server_port)))
 c=http.client.HTTPSConnection('127.0.0.1',srv.server_port,context=ctx,timeout=4);c.connect()
 assert hashlib.sha256(c.sock.getpeercert(True)).digest()==base64.b64decode(srv.pin)
 body=json.dumps(dict(model=model,messages=[dict(role='user',content='Өвөл Үүл')])).encode()
 c.request('POST','/chat',body,{'Authorization':'Bearer '+key})
 r=c.getresponse();assert r.status==status,r.status
 if status==200:assert json.loads(r.read())['message']['content']=='Өвөл Үүл'
 c.close();print(status,'OK')
for s in (mock,srv):s.shutdown();s.server_close()
