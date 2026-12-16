/*
 * Página /chamados: lista com filtros.
 * Status e prioridade são filtrados na API e ficam na URL (?status=...),
 * para que os números da página inicial abram a lista já filtrada.
 * A busca por texto filtra no navegador.
 */
(() => {
    "use strict";
    const { api, criar, etiqueta, formatarData, linhaEstado } = App;

    const form = document.getElementById("filtros");
    const busca = document.getElementById("filtroBusca");
    const status = document.getElementById("filtroStatus");
    const prioridade = document.getElementById("filtroPrioridade");
    const lista = document.getElementById("listaChamados");
    const contagem = document.getElementById("contagem");
    const COLUNAS = 6;

    let chamados = [];

    const parametrosUrl = new URLSearchParams(location.search);
    status.value = parametrosUrl.get("status") || "";
    prioridade.value = parametrosUrl.get("prioridade") || "";

    function linha(chamado) {
        return criar("tr", {}, [
            criar("td", { classe: "col-id", texto: `#${chamado.id}` }),
            criar("td", {}, [
                criar("a", { classe: "link-linha", href: `/chamados/${chamado.id}`, texto: chamado.titulo })
            ]),
            criar("td", {}, [etiqueta(chamado.prioridade)]),
            criar("td", {}, [etiqueta(chamado.status)]),
            criar("td", { texto: chamado.tecnico ? chamado.tecnico.nome : "Sem técnico" }),
            criar("td", { texto: formatarData(chamado.dataAbertura) })
        ]);
    }

    function mostrar() {
        const termo = busca.value.trim().toLowerCase().replace(/^#/, "");
        const visiveis = chamados.filter(chamado => !termo
            || chamado.titulo.toLowerCase().includes(termo)
            || String(chamado.id) === termo);

        const filtrando = termo || status.value || prioridade.value;
        if (visiveis.length === 0) {
            lista.replaceChildren(filtrando
                ? linhaEstado(COLUNAS, "Nenhum chamado encontrado", "Tente outros filtros.")
                : linhaEstado(COLUNAS, "Nenhum chamado ainda", "Os chamados abertos aparecem aqui."));
            contagem.textContent = "";
            return;
        }
        lista.replaceChildren(...visiveis.map(linha));
        contagem.textContent = visiveis.length === 1 ? "1 chamado" : `${visiveis.length} chamados`;
    }

    async function carregar() {
        const parametros = new URLSearchParams();
        if (status.value) parametros.set("status", status.value);
        if (prioridade.value) parametros.set("prioridade", prioridade.value);
        const consulta = parametros.toString();
        history.replaceState(null, "", consulta ? `?${consulta}` : location.pathname);

        lista.replaceChildren(linhaEstado(COLUNAS, "Carregando chamados…"));
        contagem.textContent = "";
        try {
            chamados = await api(consulta ? `/api/chamados?${consulta}` : "/api/chamados");
            chamados.sort((a, b) => b.id - a.id);
            mostrar();
        } catch (erro) {
            lista.replaceChildren(linhaEstado(COLUNAS, "Não foi possível carregar os chamados", erro.message, true));
        }
    }

    status.addEventListener("change", carregar);
    prioridade.addEventListener("change", carregar);
    busca.addEventListener("input", mostrar);
    form.addEventListener("submit", evento => evento.preventDefault());
    form.addEventListener("reset", () => setTimeout(carregar));

    carregar();
})();
