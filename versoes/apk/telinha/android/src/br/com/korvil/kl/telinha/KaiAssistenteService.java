package br.com.korvil.kl.telinha;

import android.service.voice.VoiceInteractionService;

/**
 * Kai como assistente primário do celular: é este serviço que faz o Kai
 * aparecer na lista de "assistente digital padrão" das configurações,
 * do lado do Google/Gemini/Meta. O aplicativo continua sendo o KORVIL;
 * o Kai é o assistente dentro dele.
 */
public class KaiAssistenteService extends VoiceInteractionService {
}
