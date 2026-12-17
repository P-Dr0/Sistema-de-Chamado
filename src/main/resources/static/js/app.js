/*
 * Utilidades comuns a todas as páginas (window.App).
 *
 * Carregado no <head> com defer (não bloqueia a renderização). Os scripts de cada
 * página também usam defer, e o navegador os executa na ordem do documento:
 * este primeiro, então window.App já existe quando eles rodam.
 *
 * Todo texto vindo da API entra na página por textContent, nunca innerHTML.
 */
window.App = (() => {
    "use strict";

    const meta = nome => document.querySelector(`meta[name="${nome}"]`)?.content || "";

    const usuario = {
        get perfil() { return meta("usuario-perfil"); },
        get id() { return Number(meta("usuario-id")) || null; },
        get logado() { return Boolean(meta("usuario-perfil")); }
    };

    const ROTULOS = {
        ABERTO: "Aberto",
        EM_ANDAMENTO: "Em andamento",
        RESOLVIDO: "Resolvido",
        FECHADO: "Fechado",
        BAIXA: "Baixa",
        MEDIA: "Média",
        ALTA: "Alta"
    };

    function rotulo(valor) {
        return ROTULOS[valor] || valor || "—";
    }

    /** Cria um elemento: criar("a", {texto, classe, href: "..."}, [filhos]). */
    function criar(tag, opcoes = {}, filhos = []) {
        const elemento = document.createElement(tag);
        Object.entries(opcoes).forEach(([nome, valor]) => {
            if (valor === undefined || valor === null || valor === false) return;
            if (nome === "texto") elemento.textContent = valor;
            else if (nome === "classe") elemento.className = valor;
            else elemento.setAttribute(nome, valor === true ? "" : valor);
        });
        filhos.filter(Boolean).forEach(filho => elemento.append(filho));
        return elemento;
    }

    function etiqueta(valor) {
        return criar("span", { classe: `etiqueta etiqueta-${valor}`, texto: rotulo(valor) });
    }

    function formatarData(iso, comHora = true) {
        if (!iso) return "—";
        const opcoes = comHora ? { dateStyle: "short", timeStyle: "short" } : { dateStyle: "short" };
        return new Date(iso).toLocaleString("pt-BR", opcoes);
    }

    function cabecalhos() {
        const cabecalho = { "Content-Type": "application/json", Accept: "application/json" };
        const nome = meta("_csrf_header");
        if (nome) cabecalho[nome] = meta("_csrf");
        return cabecalho;
    }

    async function mensagemDeErro(resposta) {
        const texto = (await resposta.text()).trim();
        const legivel = texto && !texto.startsWith("{") && !texto.startsWith("<") ? texto : "";
        if (resposta.status === 401) return "Sua sessão expirou. Entre novamente para continuar.";
        if (resposta.status === 403) return legivel || "Seu perfil não tem permissão para esta ação.";
        return legivel || `Não foi possível concluir (erro ${resposta.status}).`;
    }

    /** Chamadas à API: lançam Error com mensagem pronta para mostrar. */
    async function api(url, metodo = "GET", corpo) {
        let resposta;
        try {
            resposta = await fetch(url, {
                method: metodo,
                headers: cabecalhos(),
                body: corpo === undefined ? undefined : JSON.stringify(corpo)
            });
        } catch (e) {
            throw new Error("Sem conexão com o servidor. Tente de novo em instantes.");
        }
        if (!resposta.ok) throw new Error(await mensagemDeErro(resposta));
        return resposta.status === 204 ? null : resposta.json();
    }

    /** Mostra um aviso (sucesso, erro ou info) num elemento com role="status". */
    function avisar(elemento, texto, tipo = "erro") {
        if (!elemento) return;
        elemento.hidden = !texto;
        elemento.className = `aviso aviso-${tipo}`;
        elemento.textContent = texto || "";
    }

    /** Linha única de tabela para carregando, vazio ou erro. */
    function linhaEstado(colunas, titulo, detalhe, erro = false) {
        return criar("tr", {}, [
            criar("td", { colspan: colunas, classe: erro ? "estado estado-erro" : "estado" }, [
                criar("strong", { texto: titulo }),
                detalhe ? document.createTextNode(detalhe) : null
            ])
        ]);
    }

    /*
     * Menu lateral no celular. Fechado, o CSS o tira do Tab (visibility: hidden).
     * Ao abrir, o foco vai para o primeiro link; ao fechar (Esc ou toque fora), volta ao botão.
     */
    document.addEventListener("DOMContentLoaded", () => {
        const botao = document.getElementById("abrirMenu");
        const fundo = document.getElementById("fundoMenu");
        const menu = document.getElementById("menuLateral");
        if (!botao || !fundo || !menu) return;

        const aberto = () => document.body.classList.contains("menu-aberto");
        const alternar = abrir => {
            document.body.classList.toggle("menu-aberto", abrir);
            botao.setAttribute("aria-expanded", String(abrir));
            fundo.hidden = !abrir;
            if (abrir) menu.querySelector("a, button")?.focus();
            else botao.focus();
        };
        botao.addEventListener("click", () => alternar(!aberto()));
        fundo.addEventListener("click", () => alternar(false));
        document.addEventListener("keydown", evento => {
            if (evento.key === "Escape" && aberto()) alternar(false);
        });
    });

    /** Contador "N/máximo" para campos com maxlength (ex.: descrição do chamado). */
    function contarCaracteres(campo, saida) {
        const maximo = Number(campo.getAttribute("maxlength"));
        const atualizar = () => {
            const usados = campo.value.length;
            saida.textContent = `${usados}/${maximo}`;
            saida.classList.toggle("contador-limite", usados >= maximo);
        };
        campo.addEventListener("input", atualizar);
        atualizar();
        return atualizar;
    }

    return { usuario, rotulo, criar, etiqueta, formatarData, api, avisar, linhaEstado, contarCaracteres };
})();
