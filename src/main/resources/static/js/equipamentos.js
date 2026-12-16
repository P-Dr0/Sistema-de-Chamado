/* Página /equipamentos: lista pública com filtro por local e cadastro (somente administrador). */
(() => {
    "use strict";
    const { api, criar, avisar, linhaEstado } = App;

    const lista = document.getElementById("listaEquipamentos");
    const contagem = document.getElementById("contagemEquipamentos");
    const filtroLocal = document.getElementById("filtroLocal");
    const form = document.getElementById("formEquipamento");
    const COLUNAS = 4;

    let equipamentos = [];

    function mostrar() {
        const localId = Number(filtroLocal.value);
        const visiveis = localId ? equipamentos.filter(e => e.local && e.local.id === localId) : equipamentos;
        history.replaceState(null, "", localId ? `?local=${localId}` : location.pathname);
        contagem.textContent = visiveis.length === 1 ? "1 equipamento" : `${visiveis.length} equipamentos`;

        if (visiveis.length === 0) {
            lista.replaceChildren(linhaEstado(COLUNAS, localId ? "Nenhum equipamento neste local" : "Nenhum equipamento cadastrado"));
            return;
        }
        lista.replaceChildren(...visiveis.map(e => criar("tr", {}, [
            criar("td", { texto: e.nome }),
            criar("td", { texto: e.marca || "—" }),
            criar("td", { texto: e.numeroSerie }),
            criar("td", { texto: e.local ? e.local.nome : "—" })
        ])));
    }

    async function carregar() {
        lista.replaceChildren(linhaEstado(COLUNAS, "Carregando equipamentos…"));
        try {
            const [locais, todos] = await Promise.all([api("/api/locais"), api("/api/equipamentos")]);
            equipamentos = todos;

            const escolhido = filtroLocal.value || new URLSearchParams(location.search).get("local") || "";
            filtroLocal.replaceChildren(new Option("Todos", ""), ...locais.map(l => new Option(l.nome, l.id)));
            filtroLocal.value = escolhido;

            if (form) {
                const select = document.getElementById("localEquipamento");
                const atual = select.value;
                select.replaceChildren(new Option(locais.length ? "Selecione" : "Cadastre um local primeiro", ""),
                    ...locais.map(l => new Option(l.nome, l.id)));
                select.value = atual;
            }
            mostrar();
        } catch (erro) {
            lista.replaceChildren(linhaEstado(COLUNAS, "Não foi possível carregar os equipamentos", erro.message, true));
        }
    }

    if (form) {
        const aviso = document.getElementById("avisoEquipamento");
        const campos = {
            nome: [document.getElementById("nomeEquipamento"), "Informe o nome."],
            serie: [document.getElementById("serieEquipamento"), "Informe o número de série."],
            local: [document.getElementById("localEquipamento"), "Escolha o local."]
        };

        function validar() {
            let primeiroInvalido = null;
            Object.values(campos).forEach(([campo, mensagem]) => {
                const vazio = !campo.value.trim();
                document.getElementById(campo.getAttribute("aria-describedby")).textContent = vazio ? mensagem : "";
                campo.setAttribute("aria-invalid", String(vazio));
                if (vazio && !primeiroInvalido) primeiroInvalido = campo;
            });
            primeiroInvalido?.focus();
            return !primeiroInvalido;
        }

        form.addEventListener("submit", async evento => {
            evento.preventDefault();
            avisar(aviso, "");
            if (!validar()) return;

            const botao = form.querySelector("button[type=submit]");
            botao.disabled = true;
            try {
                const criado = await api("/api/equipamentos", "POST", {
                    nome: campos.nome[0].value.trim(),
                    marca: document.getElementById("marcaEquipamento").value.trim() || null,
                    numeroSerie: campos.serie[0].value.trim(),
                    local: { id: Number(campos.local[0].value) }
                });
                form.reset();
                avisar(aviso, `Equipamento "${criado.nome}" cadastrado.`, "sucesso");
                carregar();
            } catch (erro) {
                avisar(aviso, erro.message, "erro");
            } finally {
                botao.disabled = false;
            }
        });
    }

    filtroLocal.addEventListener("change", mostrar);
    carregar();
})();
