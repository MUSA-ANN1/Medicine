"""A local stand-in for Firebase, for FullFlowTest. Nothing reaches the real project.

Run from the project folder and leave it open:  python3 tools/local_firebase.py
It starts Google's Firestore emulator with firestore.rules (port 8787, see rules_test.py for how to
get it) and a tiny login server (port 9099). Any email such as doc@test.local logs in with the
password "local-test"; the part before the @ becomes the account ID.
"""
import base64, json, os, subprocess, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.path.expanduser('~/.cache/firebase/emulators/cloud-firestore-emulator-v1.19.8.jar')
JAVA = os.path.join(os.environ['JAVA_HOME'], 'bin/java') if 'JAVA_HOME' in os.environ else 'java'
PROJECT = 'esaglyk'
closed = set()


def token(uid):
    part = lambda o: base64.urlsafe_b64encode(json.dumps(o).encode()).decode().rstrip('=')
    now = int(time.time())
    return part({'alg': 'none', 'typ': 'JWT'}) + '.' + part({
        'sub': uid, 'user_id': uid, 'iss': 'https://securetoken.google.com/' + PROJECT,
        'aud': PROJECT, 'iat': now, 'exp': now + 3600, 'auth_time': now,
        'email': uid + '@test.local',
        'firebase': {'identities': {}, 'sign_in_provider': 'password'}}) + '.'


def uid_of(id_token):
    body = id_token.split('.')[1]
    return json.loads(base64.urlsafe_b64decode(body + '=' * (-len(body) % 4)))['sub']


class Login(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def answer(self, code, body):
        data = json.dumps(body).encode()
        self.send_response(code)
        self.send_header('Content-Type', 'application/json')
        self.send_header('Content-Length', str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def refuse(self, reason):
        self.answer(400, {'error': {'code': 400, 'message': reason,
                                    'errors': [{'message': reason, 'domain': 'global',
                                                'reason': 'invalid'}]}})

    def do_GET(self):
        self.answer(200, {})

    def do_POST(self):
        raw = self.rfile.read(int(self.headers.get('Content-Length', 0))).decode()
        body = json.loads(raw) if raw.startswith('{') else {}
        if 'signInWithPassword' in self.path or 'verifyPassword' in self.path:
            uid = body['email'].split('@')[0]
            if body['password'] != 'local-test':
                return self.refuse('INVALID_LOGIN_CREDENTIALS')
            return self.answer(200, {'localId': uid, 'email': body['email'], 'registered': True,
                                     'idToken': token(uid), 'refreshToken': uid,
                                     'expiresIn': '3600'})
        if 'lookup' in self.path or 'getAccountInfo' in self.path:
            uid = uid_of(body['idToken'])
            if uid in closed:
                return self.refuse('USER_DISABLED')
            return self.answer(200, {'users': [{
                'localId': uid, 'email': uid + '@test.local', 'emailVerified': False,
                'providerUserInfo': [{'providerId': 'password', 'email': uid + '@test.local',
                                      'federatedId': uid + '@test.local'}]}]})
        if '/token' in self.path:
            uid = body.get('refreshToken') or body.get('refresh_token', '')
            return self.answer(200, {'access_token': token(uid), 'id_token': token(uid),
                                     'refresh_token': uid, 'expires_in': '3600',
                                     'token_type': 'Bearer', 'user_id': uid})
        if '/close/' in self.path:
            closed.add(self.path.rsplit('/', 1)[1])
        self.answer(200, {})


database = subprocess.Popen([JAVA, '-Xmx256m', '-jar', JAR, '--host=127.0.0.1', '--port=8787',
                             '--rules=' + ROOT + '/firestore.rules'])
try:
    ThreadingHTTPServer(('127.0.0.1', 9099), Login).serve_forever()
finally:
    database.terminate()
