"""Тэнгэр — сонгосон дотоод IP дээр ажиллах түр HTTPS холболт."""
import sys, pathlib, json, ipaddress, base64, ssl, socket, secrets, tempfile, datetime, http.client, threading
from http.server import BaseHTTPRequestHandler,ThreadingHTTPServer
from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.x509.oid import NameOID
config=pathlib.Path(__file__).resolve().parents[2]/'Backup'/'TengerAgent-Step1.zip'
def model_name():
    import zipfile
    if not config.exists():return 'qwen-cpu:latest'
    with zipfile.ZipFile(config) as z:
        return json.loads(z.read('TengerAgent/config.json'))['model']
def local(ip):
    addr=ipaddress.ip_address(ip)
    return any(addr in ipaddress.ip_network(n) for n in ('192.168.0.0/16','10.0.0.0/8','172.16.0.0/12'))
def make_context(host):
    key=ec.generate_private_key(ec.SECP256R1())
    name=x509.Name([x509.NameAttribute(NameOID.COMMON_NAME,host)])
    now=datetime.datetime.now(datetime.timezone.utc)
    cert=(x509.CertificateBuilder().subject_name(name).issuer_name(name).public_key(key.public_key())
          .serial_number(x509.random_serial_number()).not_valid_before(now-datetime.timedelta(minutes=10))
          .not_valid_after(now+datetime.timedelta(days=3)).add_extension(x509.SubjectAlternativeName([x509.IPAddress(ipaddress.ip_address(host))]),False).sign(key,hashes.SHA256()))
    ctx=ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    ctx.minimum_version=ssl.TLSVersion.TLSv1_2
    with tempfile.TemporaryDirectory() as d:
        pem=pathlib.Path(d)/'pair.pem'
        pem.write_bytes(cert.public_bytes(serialization.Encoding.PEM)+key.private_bytes(serialization.Encoding.PEM,serialization.PrivateFormat.PKCS8,serialization.NoEncryption()))
        ctx.load_cert_chain(pem)
    return ctx,base64.b64encode(cert.fingerprint(hashes.SHA256())).decode()
class API(BaseHTTPRequestHandler):
    def log_message(self,*args):pass
    def do_POST(self):
        if self.path!='/chat':return self.send_error(404)
        if not secrets.compare_digest(self.headers.get('Authorization','').encode(),('Bearer '+self.server.token).encode()):return self.send_error(401)
        try:
            size=int(self.headers.get('Content-Length',0))
            if not 0<size<=300000:raise ValueError()
            data=json.loads(self.rfile.read(size))
            msg=data['messages']
            if not (isinstance(msg,list) and 0<len(msg)<=12 and data['model']==self.server.model):raise ValueError()
            safe=[]
            for m in msg:
                if not (m['role'] in ('system','user','assistant') and isinstance(m['content'],str)):raise ValueError()
                safe.append(dict(role=m['role'],content=m['content']))
        except Exception:return self.send_error(400)
        if not self.server.slot.acquire(False):return self.send_error(429)
        c=http.client.HTTPConnection('127.0.0.1',self.server.ollama,timeout=90)
        try:
            body=json.dumps(dict(model=self.server.model,messages=safe,stream=False,options=dict(num_ctx=4096,num_predict=1200)),ensure_ascii=False).encode()
            c.request('POST','/api/chat',body,{'Content-Type':'application/json'})
            r=c.getresponse()
            if r.status!=200:return self.send_error(502)
            ans=json.loads(r.read(1000000))['message']['content']
            out=json.dumps({'message':{'content':ans}},ensure_ascii=False).encode()
            self.send_response(200);self.send_header('Content-Type','application/json');self.send_header('Content-Length',str(len(out)));self.end_headers();self.wfile.write(out)
        except Exception:self.send_error(503)
        finally:c.close();self.server.slot.release()
class Server(ThreadingHTTPServer):
    def get_request(self):
        s,a=super().get_request();s.settimeout(10)
        try:return self.ctx.wrap_socket(s,server_side=True),a
        except Exception:s.close();raise
    def handle_error(self,*a):pass
def create(ip,port,model,ollama=11434):
    srv=Server((ip,port),API)
    srv.ctx,srv.pin=make_context(ip)
    srv.token=secrets.token_urlsafe(24);srv.model=model;srv.ollama=ollama;srv.slot=threading.Lock()
    return srv
if __name__=='__main__':
    ips=[a for a in socket.gethostbyname_ex(socket.gethostname())[2] if local(a)]
    print('Боломжит хаяг',ips)
    addr=input('Өөрийн Wi-Fi сүлжээний IPv4 хаяг оруулна уу: ').strip()
    if not local(addr):sys.exit('Дотоод хаяг шаардлагатай.')
    model=input('Ollama загвар (Enter = '+model_name()+'): ').strip() or model_name()
    port=int(input('Порт (Enter = 8743): ') or 8743)
    with create(addr,port,model) as srv:
        print('Хаяг',addr+':'+str(port),'\nЗагвар',model,'\nСертификатын код',srv.pin,'\nТүр түлхүүр',srv.token,'\nЭдгээрийг зөвхөн утасныхаа тохиргоонд оруулна уу. Ctrl+C дарж зогсооно.')
        # Зогсоох скрипт зөвхөн өөрийн түр дохионы файлыг ашиглана.
        marker=pathlib.Path(__file__).with_name('stop.flag');marker.unlink(missing_ok=True)
        srv.timeout=.7
        try:
            while not marker.exists():srv.handle_request()
        except KeyboardInterrupt:pass
        marker.unlink(missing_ok=True)
