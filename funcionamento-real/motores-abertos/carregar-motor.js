// K-ONECTOR:motor:korvil — carrega o motor aberto da dona sob demanda (pesos no aparelho)
export const MOTOR={"ia": "KORVIL", "key": "korvil", "motor": "Transformers.js + ONNX Runtime Web", "licenca": "Apache-2.0 / MIT", "fonte": "huggingface/transformers.js + microsoft/onnxruntime", "uso": "todas juntas rodando no navegador/app", "repo_dona": "korvil-app", "regra": "arquivo do motor SO na dona; outras IAs so comando/link K-ONECTOR, sem duplicar arquivo inteiro", "pesos": "pesos grandes baixam uma vez no aparelho dele, nao pesam no repo"};
export async function carregarMotor(){return MOTOR}
