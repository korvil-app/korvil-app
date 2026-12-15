// KORVIL WhatsApp v1 — servidor Node (sem biblioteca obrigatória).
import http from "node:http";
const port = process.env.PORT || 3000;
http.createServer(async (req, res) => {
  const url = new URL(req.url, "http://localhost");
  if (req.method === "GET") {
    const ok = url.searchParams.get("hub.verify_token") === process.env.VERIFY_TOKEN;
    res.writeHead(ok ? 200 : 403); return res.end(ok ? url.searchParams.get("hub.challenge") : "forbidden");
  }
  let raw = ""; for await (const c of req) raw += c;
  const body = JSON.parse(raw || "{}");
  const msg = body?.entry?.[0]?.changes?.[0]?.value?.messages?.[0];
  if (msg) {
    const texto = (msg.text?.body || msg.interactive?.list_reply?.id || msg.interactive?.button_reply?.id || "").toLowerCase();
    const resposta = texto.includes("k-tp") || texto.includes("treino")
      ? "K-TP — Fitness & Performance Total. Toque em Projeto TRANSFORMAÇÃO ou peça seu treino."
      : texto.includes("projeto")
      ? "PROJETO TRANSFORMAÇÃO: informe e-mail e ID para acessar, ou toque em COMEÇAR INSCRIÇÃO."
      : "CENTRAL KORVIL — SETORES: K-ALMA, K-AFORTUNADO, K-TP, SISTEMA K. SERVIÇOS: Desenvolvimento Humano, Cursos, Negócios. ECOSSISTEMA: K.L, K-OMFOME.";
    await fetch(`https://graph.facebook.com/v21.0/${process.env.WHATSAPP_PHONE_ID}/messages`, {
      method: "POST",
      headers: { "Authorization": `Bearer ${process.env.WHATSAPP_TOKEN}`, "Content-Type": "application/json" },
      body: JSON.stringify({ messaging_product: "whatsapp", to: msg.from, type: "text", text: { body: resposta } })
    });
  }
  res.writeHead(200); res.end("ok");
}).listen(port, () => console.log("KORVIL WhatsApp v1 na porta", port));
