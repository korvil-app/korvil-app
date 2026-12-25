# KORVIL — Guardião de Bateria (V95)

Quem cuida da bateria do celular: o **Guardião de Bateria do KORVIL**, módulo do
app (celular + PC + index único). Regras em `guardiao-bateria.json`, lidas pelo app
com fallback embutido.

- Monitora nível, saúde, temperatura, voltagem e se está carregando.
- Reconhece a fonte **automaticamente**, sem escolher uma única forma: tomada
  (elétrica), USB/computador/powerbank, sem fio, dock — e painel **solar** ligado
  por cabo aparece como a fonte do carregador conectado (USB/AC), com a velocidade
  que o Android expõe.
- Modos normal / economia / extremo: brilho, pausar sincronizações do próprio
  KORVIL, reduzir animações, alertas em 20/15/10% e bateria cheia, apps que mais
  consomem onde o Android permitir.
- **Limite real:** software não cria energia nem carrega sem fonte física
  conectada. Solar/elétrica/sem fio dependem do carregador/painel/base real
  ligado ao aparelho. Otimizar reduz o consumo e faz durar mais; não multiplica
  a bateria física.
