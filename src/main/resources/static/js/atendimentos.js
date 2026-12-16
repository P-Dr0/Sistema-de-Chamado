/*
 * Página /atendimentos (técnico): quadro com os chamados atribuídos
 * (GET /api/chamados/atribuidos) e lista dos abertos sem técnico.
 */
(() => {
    "use strict";
    const { api, criar, etiqueta, formatarData, avisar } = App;

    const aviso = document.getElementById("avisoAtendimentos");
    const semTecnico = document.getElementById("semTecnico");

    function ficha(chamado) {
        return criar("li", {}, [
            criar("a", { classe: "ficha", href: `/chamados/${chamado.id}` }, [
                criar("strong", { texto: `#${chamado.id} · ${chamado.titulo}` }),
                etiqueta(chamado.prioridade),
                criar("small", { texto: ` aberto em ${formatarData(chamado.dataAbertura, false)}` })
            ])
        ]);
    }

    function itemSemTecnico(chamado) {
        return criar("li", {}, [
            criar("a", { href: `/chamados/${chamado.id}` }, [
                criar("span", { classe: "recente-id", texto: `#${chamado.id}` }),
                criar("span", { classe: "recente-titulo", texto: chamado.titulo }),
                etiqueta(chamado.prioridade)
            ])
        ]);
    }

    async function carregar() {
        try {
            const [meus, abertos] = await Promise.all([
                api("/api/chamados/atribuidos"),
                api("/api/chamados?status=ABERTO")
            ]);

            ["ABERTO", "EM_ANDAMENTO", "RESOLVIDO"].forEach(status => {
                const daColuna = meus.filter(chamado => chamado.status === status);
                document.querySelector(`[data-contagem="${status}"]`).textContent = daColuna.length;
                document.querySelector(`[data-coluna="${status}"]`).replaceChildren(...(daColuna.length
                    ? daColuna.map(ficha)
                    : [criar("li", { classe: "quadro-vazio", texto: "Nada por aqui." })]));
            });

            const livres = abertos.filter(chamado => !chamado.tecnico);
            semTecnico.replaceChildren(...(livres.length
                ? livres.map(itemSemTecnico)
                : [criar("li", { classe: "estado", texto: "Nenhum chamado aguardando técnico." })]));
        } catch (erro) {
            avisar(aviso, erro.message, "erro");
        }
    }

    carregar();
})();
