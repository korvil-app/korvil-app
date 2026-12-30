# KORVIL — Cérebro Offline do ALFA em Loop
<!-- K-ONECTOR:cerebro-offline-loop:sincronizar -->
Cérebro interno offline do ALFA gravando sempre o que já está dentro dos repositórios e usando isso. Sempre que atualizar online jogando para os repositórios, atualiza o offline também de novo: volta para dentro dele já atualizado, offline mais atualizado. Ciclo/looping automático, nunca atrasado, nunca do zero (base: funcionamento-real/fluxo-pesos + reconhecimento-geral + inventário dos repositórios + conceitos dos 27).

**Todas evoluem:** já vai atualizando e evoluindo todas as outras; todas se evoluem por si próprias e também em conjunto, nas milhares de combinações (pares+trios das 27). K-TP treina todas: todos os tipos de serviço, lógica, ideias, todas as coisas, todo mundo — cada uma na sua função.

**Leve:** gravado de forma criptografada e em camadas, para não pesar nada e ficar sempre muito leve — carrega só a camada necessária:
- `camada-0-manifesto.json` (~1 KB): versão, hashes, o que mudou
- `camada-1-mapa.json`: 27 conceitos e donos
- `camada-2-pesos.json.gz.b64`: pesos binários compactados
- `camada-3-memoria.jsonl.gz.b64`: memória/exemplos compactados
- `camada-4-evolucao.json.gz.b64`: evolução de todas + combinações
- Criptografia AES-GCM binária com senha só no aparelho dele (cofre ARMAGEDOM); nenhuma senha/chave neste repositório.

Um dono por função: ALFA cérebro/memória · K-TP treina/testa todas · ESCRITUARIO atualiza/envia · K-ONECTOR comando · GENESIS prompts (só nele) · K-O.D código · ARMAGEDOM cofre · K-LONE cópia · K-OSMOS motor do teste.

Nível real: classificador centroide TF-IDF (peso de memória) treinado nos dados existentes, acurácia held-out no manifesto. Meta dele: nota 50. Treino neural LoRA ainda precisa GPU/PC e pesos base no aparelho — workflow em funcionamento-real/fluxo-pesos.
