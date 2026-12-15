# KORVIL WhatsApp v1 — servidor Python (só biblioteca padrão).
import json, os, urllib.request
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import urlparse, parse_qs

def responder(para, texto):
    dados = json.dumps({"messaging_product": "whatsapp", "to": para,
                        "type": "text", "text": {"body": texto}}).encode()
    req = urllib.request.Request(
        f"https://graph.facebook.com/v21.0/{os.environ['WHATSAPP_PHONE_ID']}/messages",
        data=dados, headers={"Authorization": f"Bearer {os.environ['WHATSAPP_TOKEN']}",
                             "Content-Type": "application/json"})
    urllib.request.urlopen(req)

class Ponte(BaseHTTPRequestHandler):
    def do_GET(self):
        q = parse_qs(urlparse(self.path).query)
        ok = q.get("hub.verify_token", [""])[0] == os.environ.get("VERIFY_TOKEN")
        self.send_response(200 if ok else 403); self.end_headers()
        self.wfile.write((q.get("hub.challenge", ["forbidden"])[0] if ok else "forbidden").encode())
    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers.get("Content-Length", 0))) or b"{}")
        try:
            msg = body["entry"][0]["changes"][0]["value"]["messages"][0]
            texto = (msg.get("text", {}).get("body") or "").lower()
            if "k-tp" in texto or "treino" in texto:
                r = "K-TP — Fitness & Performance Total. Toque em Projeto TRANSFORMAÇÃO ou peça seu treino."
            elif "projeto" in texto:
                r = "PROJETO TRANSFORMAÇÃO: informe e-mail e ID para acessar, ou toque em COMEÇAR INSCRIÇÃO."
            else:
                r = "CENTRAL KORVIL — SETORES: K-ALMA, K-AFORTUNADO, K-TP, SISTEMA K. SERVIÇOS: Desenvolvimento Humano, Cursos, Negócios. ECOSSISTEMA: K.L, K-OMFOME."
            responder(msg["from"], r)
        except Exception:
            pass
        self.send_response(200); self.end_headers(); self.wfile.write(b"ok")

if __name__ == "__main__":
    HTTPServer(("0.0.0.0", int(os.environ.get("PORT", "3000"))), Ponte).serve_forever()
