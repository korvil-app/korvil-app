// KORVIL WhatsApp v1 — ponte separada. Não altera nenhuma versão existente.
// Segredos ficam fora do código (variáveis do servidor): WHATSAPP_TOKEN,
// WHATSAPP_PHONE_ID, VERIFY_TOKEN, KORVIL_APIS_JSON.
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "GET") {
      const ok = url.searchParams.get("hub.verify_token") === env.VERIFY_TOKEN;
      return new Response(ok ? url.searchParams.get("hub.challenge") : "forbidden",
        { status: ok ? 200 : 403 });
    }
    if (request.method !== "POST") return new Response("ok");
    const body = await request.json().catch(() => ({}));
    const msg = body?.entry?.[0]?.changes?.[0]?.value?.messages?.[0];
    if (!msg) return new Response("ok");
    const texto = (msg.text?.body || msg.interactive?.list_reply?.id ||
      msg.interactive?.button_reply?.id || "").trim();
    const resposta = rotear(texto);
    await fetch(`https://graph.facebook.com/v21.0/${env.WHATSAPP_PHONE_ID}/messages`, {
      method: "POST",
      headers: { "Authorization": `Bearer ${env.WHATSAPP_TOKEN}`,
                 "Content-Type": "application/json" },
      body: JSON.stringify({ messaging_product: "whatsapp", to: msg.from,
        type: "text", text: { body: resposta } })
    });
    return new Response("ok");
  }
};
function rotear(texto) {
  const t = texto.toLowerCase();
  if (t.includes("k-tp") || t.includes("treino"))
    return "K-TP — Fitness & Performance Total. Toque em Projeto TRANSFORMAÇÃO ou peça seu treino.";
  if (t.includes("projeto"))
    return "PROJETO TRANSFORMAÇÃO: informe e-mail e ID para acessar, ou toque em COMEÇAR INSCRIÇÃO.";
  return "CENTRAL KORVIL — SETORES: K-ALMA, K-AFORTUNADO, K-TP, SISTEMA K. SERVIÇOS: Desenvolvimento Humano, Cursos, Negócios. ECOSSISTEMA: K.L, K-OMFOME.";
}
