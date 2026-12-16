/* Página /locais: lista pública e cadastro (somente administrador). */
(() => {
    "use strict";
    const { api, criar, avisar, linhaEstado } = App;

    const lista = document.getElementById("listaLocais");
    const contagem = document.getElementById("contagemLocais");
    const form = document.getElementById("formLocal");

    async function carregar() {
        lista.replaceChildren(linhaEstado(3, "Carregando locais…"));
        try {
            const [locais, equipamentos] = await Promise.all([api("/api/locais"), api("/api/equipamentos")]);
            contagem.textContent = locais.length === 1 ? "1 local" : `${locais.length} locais`;
            if (locais.length === 0) {
                lista.replaceChildren(linhaEstado(3, "Nenhum local cadastrado",
                    form ? "Cadastre o primeiro ao lado." : ""));
                return;
            }
            lista.replaceChildren(...locais.map(local => {
                const quantidade = equipamentos.filter(e => e.local && e.local.id === local.id).length;
                return criar("tr", {}, [
                    criar("td", { classe: "col-id", texto: `#${local.id}` }),
                    criar("td", { texto: local.nome }),
                    criar("td", {}, [quantidade
                        ? criar("a", { href: `/equipamentos?local=${local.id}`, texto: quantidade === 1 ? "1 equipamento" : `${quantidade} equipamentos` })
                        : document.createTextNode("Nenhum")])
                ]);
            }));
        } catch (erro) {
            lista.replaceChildren(linhaEstado(3, "Não foi possível carregar os locais", erro.message, true));
        }
    }

    if (form) {
        const nome = document.getElementById("nomeLocal");
        const erroNome = document.getElementById("erroNomeLocal");
        const aviso = document.getElementById("avisoLocal");

        form.addEventListener("submit", async evento => {
            evento.preventDefault();
            avisar(aviso, "");
            const valor = nome.value.trim();
            erroNome.textContent = valor ? "" : "Informe o nome do local.";
            nome.setAttribute("aria-invalid", String(!valor));
            if (!valor) { nome.focus(); return; }

            const botao = form.querySelector("button");
            botao.disabled = true;
            try {
                const local = await api("/api/locais", "POST", { nome: valor });
                form.reset();
                avisar(aviso, `Local "${local.nome}" cadastrado.`, "sucesso");
                carregar();
            } catch (erro) {
                avisar(aviso, erro.message, "erro");
            } finally {
                botao.disabled = false;
            }
        });
    }

    carregar();
})();
