/*
 * Página /chamados/novo: formulário de abertura.
 * Valida no navegador (mensagem junto de cada campo) e envia para POST /api/chamados.
 * O servidor valida de novo; os erros dele aparecem no aviso do topo.
 */
(() => {
    "use strict";
    const { api, avisar, contarCaracteres } = App;

    const form = document.getElementById("formNovoChamado");
    const aviso = document.getElementById("avisoNovo");
    const botao = document.getElementById("botaoEnviar");
    const selectLocal = document.getElementById("local");
    const selectEquipamento = document.getElementById("equipamento");

    let equipamentos = [];

    function erroCampo(campo, mensagem) {
        const erro = document.getElementById(`erro${campo.id[0].toUpperCase()}${campo.id.slice(1)}`);
        erro.textContent = mensagem;
        campo.setAttribute("aria-invalid", mensagem ? "true" : "false");
        return !mensagem;
    }

    function validar() {
        const titulo = form.titulo;
        const descricao = form.descricao;
        const tituloOk = erroCampo(titulo, titulo.value.trim() ? "" : "Informe um título.");
        const descricaoOk = erroCampo(descricao, descricao.value.trim() ? "" : "Descreva o problema.");
        if (!tituloOk) titulo.focus();
        else if (!descricaoOk) descricao.focus();
        return tituloOk && descricaoOk;
    }

    function atualizarEquipamentos() {
        const localId = Number(selectLocal.value);
        const doLocal = equipamentos.filter(e => e.local && e.local.id === localId);
        selectEquipamento.replaceChildren(new Option(
            !localId ? "Escolha um local primeiro" : doLocal.length ? "Nenhum" : "Nenhum equipamento neste local", ""));
        doLocal.forEach(e => selectEquipamento.append(new Option(`${e.nome} (${e.numeroSerie})`, e.id)));
        selectEquipamento.disabled = !localId || doLocal.length === 0;
    }

    async function carregarVinculos() {
        try {
            const [locais, lista] = await Promise.all([api("/api/locais"), api("/api/equipamentos")]);
            equipamentos = lista;
            selectLocal.replaceChildren(new Option(locais.length ? "Nenhum" : "Nenhum local cadastrado", ""));
            locais.forEach(local => selectLocal.append(new Option(local.nome, local.id)));
        } catch (erro) {
            selectLocal.replaceChildren(new Option("Não foi possível carregar os locais", ""));
        }
        atualizarEquipamentos();
    }

    form.addEventListener("submit", async evento => {
        evento.preventDefault();
        avisar(aviso, "");
        if (!validar()) return;

        const chamado = {
            titulo: form.titulo.value.trim(),
            descricao: form.descricao.value.trim(),
            prioridade: form.prioridade.value
        };
        if (selectLocal.value) chamado.local = { id: Number(selectLocal.value) };
        if (selectEquipamento.value) chamado.equipamento = { id: Number(selectEquipamento.value) };

        botao.disabled = true;
        botao.textContent = "Enviando…";
        try {
            const criado = await api("/api/chamados", "POST", chamado);
            location.assign(`/chamados/${criado.id}?criado`);
        } catch (erro) {
            avisar(aviso, erro.message, "erro");
            botao.disabled = false;
            botao.textContent = "Abrir chamado";
        }
    });

    ["titulo", "descricao"].forEach(nome =>
        form[nome].addEventListener("input", () => erroCampo(form[nome], "")));
    selectLocal.addEventListener("change", atualizarEquipamentos);
    contarCaracteres(form.descricao, document.getElementById("contadorDescricao"));

    carregarVinculos();
})();
