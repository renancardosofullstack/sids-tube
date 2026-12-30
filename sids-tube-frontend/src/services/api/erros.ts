import axios from "axios";

// Causa de cada código HTTP, usada quando o servidor não explica o erro
const CAUSAS: Record<number, string> = {
  400: "Alguma informação está incorreta. Confira os campos e tente de novo.",
  401: "Sua sessão expirou. Entre na sua conta de novo.",
  403: "Sua conta não tem permissão para fazer isso.",
  404: "Não encontramos o que você procura. Pode ter sido excluído.",
  408: "O servidor demorou para responder. Tente de novo.",
  409: "Essa informação já está cadastrada.",
  413: "O arquivo ou texto enviado é grande demais.",
  429: "Muitas tentativas seguidas. Aguarde alguns minutos e tente de novo.",
};

const SEM_CONEXAO =
  "Não conseguimos falar com o servidor. Confira sua internet; se ela estiver funcionando, espere um minuto, pois o servidor pode estar iniciando.";
const SERVIDOR_FORA =
  "O servidor está fora do ar ou iniciando. Espere um minuto e tente de novo.";
const FALHA_NO_SERVIDOR =
  "O servidor teve um problema ao processar o pedido. Tente de novo mais tarde.";

function textoDoServidor(data: any): string | null {
  if (!data || typeof data !== "object") return null;
  if (typeof data.message === "string" && data.message.trim()) return data.message;
  // O erro padrão do Spring traz "status" e um "error" técnico em inglês
  if (typeof data.error === "string" && data.error.trim() && !("status" in data)) {
    return data.error;
  }
  return null;
}

// O servidor responde 403 tanto para falta de permissão quanto para login vencido
function semSessaoValida(): boolean {
  const token = localStorage.getItem("token");
  if (!token) return true;
  try {
    const conteudo = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    return JSON.parse(atob(conteudo)).exp * 1000 <= Date.now();
  } catch {
    return true;
  }
}

/**
 * Explica ao usuário o que causou o erro, sem mostrar códigos HTTP.
 * `causas` troca o texto de um código em uma tela específica.
 */
export function mensagemDeErro(erro: unknown, causas: Record<number, string> = {}): string {
  if (!axios.isAxiosError(erro)) return "Algo deu errado. Tente de novo.";
  if (!erro.response) return SEM_CONEXAO;

  const { status, data } = erro.response;
  if (causas[status]) return causas[status];
  if (status >= 502 && status <= 504) return SERVIDOR_FORA;
  if (status >= 500) return FALHA_NO_SERVIDOR;

  const texto = textoDoServidor(data);
  if (texto) return texto;
  if (status === 403 && semSessaoValida()) return CAUSAS[401];
  return CAUSAS[status] ?? "Não foi possível concluir o pedido. Tente de novo.";
}
