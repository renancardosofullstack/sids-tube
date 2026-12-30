const CHAVE = "acessibilidade";
const raiz = document.documentElement;

const ler = () => {
  try {
    return JSON.parse(localStorage.getItem(CHAVE)) || {};
  } catch {
    return {};
  }
};

const salvar = (mudanca) => {
  try {
    localStorage.setItem(CHAVE, JSON.stringify({ ...ler(), ...mudanca }));
  } catch {
    // Sem armazenamento disponível: a preferência vale só nesta visita
  }
};

const btn = document.getElementById("accessibility-btn");
const menu = document.getElementById("accessibility-menu");

const mostrarMenu = (aberto) => {
  menu.classList.toggle("hidden", !aberto);
  btn.setAttribute("aria-expanded", String(aberto));
};

btn.addEventListener("click", () => mostrarMenu(menu.classList.contains("hidden")));

document.addEventListener("keydown", (e) => {
  if (e.key === "Escape" && !menu.classList.contains("hidden")) {
    mostrarMenu(false);
    btn.focus();
  }
});

const opcoes = {
  "toggle-dark": "dark",
  "toggle-theme": "custom-scrollbar",
  "toggle-contrast": "contrast",
};

for (const [id, classe] of Object.entries(opcoes)) {
  const opcao = document.getElementById(id);
  opcao.setAttribute("aria-pressed", String(raiz.classList.contains(classe)));
  opcao.addEventListener("click", () => {
    const ativo = raiz.classList.toggle(classe);
    opcao.setAttribute("aria-pressed", String(ativo));
    salvar({ [classe]: ativo });
  });
}

const mudarFonte = (delta) => {
  const atual = parseInt(raiz.style.fontSize, 10) || 100;
  const fonte = Math.min(200, Math.max(60, atual + delta));
  raiz.style.fontSize = fonte + "%";
  salvar({ fonte });
};

document.getElementById("increase-font").addEventListener("click", () => mudarFonte(10));
document.getElementById("decrease-font").addEventListener("click", () => mudarFonte(-10));
