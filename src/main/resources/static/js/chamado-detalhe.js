/*
 * Página /chamados/{id}: dados, histórico e ações de atendimento.
 *
 * As ações aparecem conforme o perfil, espelhando as regras do servidor
 * (AtendimentoService), que é quem decide de verdade:
 *  - técnico avança o status dos chamados dele; num chamado aberto sem técnico, assume ao iniciar;
 *  - administrador atribui técnico (aberto ou em andamento) e avança o status
 *    (para iniciar, o chamado precisa ter técnico).
 */
(() => {
    "use strict";
    const { api, criar, etiqueta, formatarData, avisar, usuario, rotulo } = App;

    const id = document.getElementById("conteudo").dataset.chamadoId;
    const aviso = document.getElementById("avisoDetalhe");
    const elementos = {
        titulo: document.getElementById("tituloChamado"),
        etiquetas: document.getElementById("etiquetasChamado"),
        descricao: document.getElementById("descricao"),
        detalhes: document.getElementById("detalhes"),
        acoes: document.getElementById("acoes"),
        historico: document.getElementById("historico"),
        carregando: document.getElementById("carregandoDetalhe"),
        grade: document.getElementById("gradeDetalhe")
    };

    function revelar() {
        elementos.carregando.hidden = true;
        elementos.grade.hidden = false;
    }

    const PROXIMO = { ABERTO: "EM_ANDAMENTO", EM_ANDAMENTO: "RESOLVIDO", RESOLVIDO: "FECHADO" };
    const ACAO = { EM_ANDAMENTO: "Iniciar atendimento", RESOLVIDO: "Marcar como resolvido", FECHADO: "Fechar chamado" };
    let tecnicos = null;
    let carregouUmaVez = false;

    /** Primeira carga falhou (chamado inexistente, sem conexão): nada de "Carregando…" eterno. */
    function mostrarFalha(erro) {
        const naoExiste = /não encontrado/i.test(erro.message);
        elementos.titulo.textContent = naoExiste ? "Chamado não encontrado" : "Não foi possível carregar o chamado";
        elementos.descricao.textContent = naoExiste
            ? "Confira o número ou volte para a lista de chamados."
            : "Tente recarregar a página em instantes.";
        elementos.descricao.classList.remove("carregando");
        elementos.historico.replaceChildren();
        elementos.detalhes.replaceChildren();
        elementos.acoes.replaceChildren(
            criar("a", { classe: "botao botao-secundario largura-total", href: "/chamados", texto: "Ver todos os chamados" }));
        revelar();
    }

    function item(rotuloItem, valor) {
        return criar("div", {}, [
            criar("dt", { texto: rotuloItem }),
            valor instanceof Node ? criar("dd", {}, [valor]) : criar("dd", { texto: valor || "—" })
        ]);
    }

    function mostrarDados(chamado) {
        document.title = `#${chamado.id} ${chamado.titulo} · Sistema de Chamados`;
        elementos.titulo.textContent = chamado.titulo;
        elementos.etiquetas.replaceChildren(etiqueta(chamado.status), etiqueta(chamado.prioridade));
        elementos.descricao.textContent = chamado.descricao;
        elementos.descricao.classList.remove("carregando");
        elementos.detalhes.replaceChildren(
            item("Número", `#${chamado.id}`),
            item("Status", etiqueta(chamado.status)),
            item("Prioridade", etiqueta(chamado.prioridade)),
            item("Técnico", chamado.tecnico ? chamado.tecnico.nome : "Sem técnico"),
            item("Solicitante", chamado.solicitante && chamado.solicitante.nome),
            item("Local", chamado.local && chamado.local.nome),
            item("Equipamento", chamado.equipamento && chamado.equipamento.nome),
            item("Aberto em", formatarData(chamado.dataAbertura))
        );
    }

    function mostrarHistorico(historico) {
        if (historico.length === 0) {
            elementos.historico.replaceChildren(criar("p", {
                classe: "acoes-dica",
                texto: "Nenhuma mudança de status ainda. O chamado está como foi aberto."
            }));
            return;
        }
        elementos.historico.replaceChildren(criar("ol", { classe: "linha-tempo" }, historico.map(evento =>
            criar("li", {}, [
                criar("div", { classe: "evento" }, [
                    etiqueta(evento.statusAnterior),
                    criar("span", { "aria-hidden": "true", texto: "→" }),
                    criar("span", { classe: "sr-only", texto: "para" }),
                    etiqueta(evento.statusNovo)
                ]),
                criar("p", {
                    classe: "quando",
                    texto: `${evento.responsavel || "Responsável desconhecido"} · ${formatarData(evento.data)}`
                })
            ]))));
    }

    function podeAvancar(chamado) {
        const proximo = PROXIMO[chamado.status];
        if (!proximo) return false;
        if (usuario.perfil === "ADMIN") return proximo !== "EM_ANDAMENTO" || Boolean(chamado.tecnico);
        if (usuario.perfil === "TECNICO") {
            return chamado.tecnico ? chamado.tecnico.id === usuario.id : proximo === "EM_ANDAMENTO";
        }
        return false;
    }

    function dica(chamado) {
        if (chamado.status === "FECHADO") return "Chamado encerrado.";
        if (!usuario.logado) return "Entre como técnico ou administrador para atender este chamado.";
        if (usuario.perfil === "SOLICITANTE") return "Acompanhe aqui o andamento do seu chamado.";
        if (usuario.perfil === "TECNICO" && chamado.tecnico) return `Atendido por ${chamado.tecnico.nome}.`;
        if (usuario.perfil === "ADMIN" && chamado.status === "RESOLVIDO") return "";
        return "";
    }

    async function executar(botao, acao, mensagem) {
        botao.disabled = true;
        avisar(aviso, "");
        try {
            await acao();
            await carregar();
            avisar(aviso, mensagem, "sucesso");
        } catch (erro) {
            avisar(aviso, erro.message, "erro");
            botao.disabled = false;
        }
    }

    async function blocoAtribuir(chamado) {
        if (tecnicos === null) tecnicos = await api("/api/tecnicos").catch(() => []);
        const select = criar("select", { id: "selectTecnico", classe: "entrada" });
        select.append(new Option(tecnicos.length ? "Selecione um técnico" : "Nenhum técnico cadastrado", ""));
        tecnicos.forEach(tecnico => {
            const opcao = new Option(tecnico.nome, tecnico.id);
            opcao.selected = Boolean(chamado.tecnico) && chamado.tecnico.id === tecnico.id;
            select.append(opcao);
        });
        const botao = criar("button", {
            type: "button",
            classe: "botao botao-secundario largura-total",
            texto: chamado.tecnico ? "Trocar técnico" : "Atribuir técnico"
        });
        botao.addEventListener("click", () => {
            if (!select.value) {
                avisar(aviso, "Selecione um técnico.", "erro");
                select.focus();
                return;
            }
            executar(botao, () => api(`/api/chamados/${chamado.id}/tecnico`, "PATCH", { tecnicoId: Number(select.value) }),
                "Técnico atribuído.");
        });
        return criar("div", { classe: "campo" }, [
            criar("label", { for: "selectTecnico", texto: "Técnico responsável" }),
            select,
            botao
        ]);
    }

    async function mostrarAcoes(chamado) {
        const blocos = [];

        if (usuario.perfil === "ADMIN" && (chamado.status === "ABERTO" || chamado.status === "EM_ANDAMENTO")) {
            blocos.push(await blocoAtribuir(chamado));
        }

        if (podeAvancar(chamado)) {
            const proximo = PROXIMO[chamado.status];
            const botao = criar("button", { type: "button", classe: "botao botao-primario largura-total", texto: ACAO[proximo] });
            botao.addEventListener("click", () => executar(botao,
                () => api(`/api/chamados/${chamado.id}/status`, "PATCH", { status: proximo }),
                `Status alterado para "${rotulo(proximo)}".`));
            blocos.push(botao);
        } else if (usuario.perfil === "ADMIN" && chamado.status === "ABERTO") {
            blocos.push(criar("p", { classe: "acoes-dica", texto: "Atribua um técnico para iniciar o atendimento." }));
        }

        const texto = dica(chamado);
        if (blocos.length === 0 && texto) blocos.push(criar("p", { classe: "acoes-dica", texto }));
        if (blocos.length === 0) blocos.push(criar("p", { classe: "acoes-dica", texto: "Nenhuma ação disponível." }));
        if (!usuario.logado && chamado.status !== "FECHADO") {
            blocos.push(criar("a", { classe: "botao botao-secundario largura-total", href: "/usuarios/login", texto: "Entrar" }));
        }
        elementos.acoes.replaceChildren(...blocos);
    }

    async function carregar() {
        try {
            const [chamado, historico] = await Promise.all([
                api(`/api/chamados/${id}`),
                api(`/api/chamados/${id}/historico`)
            ]);
            mostrarDados(chamado);
            mostrarHistorico(historico);
            await mostrarAcoes(chamado);
            revelar();
        } catch (erro) {
            avisar(aviso, erro.message, "erro");
            if (!carregouUmaVez) mostrarFalha(erro);
            return;
        }
        carregouUmaVez = true;
    }

    if (new URLSearchParams(location.search).has("criado")) {
        avisar(aviso, "Chamado aberto com sucesso. Você pode acompanhar o andamento por aqui.", "sucesso");
        history.replaceState(null, "", location.pathname);
    }
    carregar();
})();
