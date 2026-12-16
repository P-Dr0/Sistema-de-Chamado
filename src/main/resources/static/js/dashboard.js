/* Comportamento do dashboard (extraído do dashboard.html sem alterações). */

/* =====================================
   FUNÇÃO PARA ESCAPAR HTML
   ===================================== */

function escaparHtml(valor) {

    const elemento =
        document.createElement("div");

    elemento.textContent =
        valor == null
            ? ""
            : String(valor);

    return elemento.innerHTML;
}


/* =====================================
   MOSTRAR MENSAGEM
   ===================================== */

function mostrarMensagem(
    id,
    texto,
    sucesso
) {

    const elemento =
        document.getElementById(id);

    if (!elemento) {

        console.error(
            "Elemento não encontrado:",
            id
        );

        return;
    }

    elemento.textContent =
        texto;

    elemento.className =
        sucesso
            ? "mensagem-operacao mensagem-sucesso"
            : "mensagem-operacao mensagem-erro";

    /*
     * Força a exibição da mensagem.
     */
    elemento.style.display =
        "block";
}


function limparMensagem(id) {

    const elemento =
        document.getElementById(id);

    if (!elemento) {
        return;
    }

    elemento.textContent =
        "";

    elemento.className =
        "mensagem-operacao";

    elemento.style.display =
        "none";
}


/* =====================================
   ACESSO RÁPIDO
   ===================================== */

async function carregarDados(
    url,
    titulo
) {

    const painel =
        document.getElementById(
            "dadosApi"
        );

    const tituloElemento =
        document.getElementById(
            "dadosTitulo"
        );

    const conteudo =
        document.getElementById(
            "dadosConteudo"
        );


    tituloElemento.textContent =
        titulo;

    painel.style.display =
        "block";

    conteudo.innerHTML =
        '<div class="api-carregando">' +
        'Carregando...' +
        '</div>';


    try {

        const resposta =
            await fetch(url);


        if (!resposta.ok) {

            const texto =
                await resposta.text();

            throw new Error(
                texto ||
                "Erro HTTP " +
                resposta.status
            );
        }


        const dados =
            await resposta.json();


        mostrarTabela(
            dados,
            conteudo
        );


    } catch (erro) {

        conteudo.innerHTML =
            '<div class="api-erro">' +
            escaparHtml(
                erro.message
            ) +
            '</div>';
    }
}


function mostrarTabela(
    dados,
    elemento
) {

    if (!Array.isArray(dados)) {

        dados = [dados];
    }


    if (dados.length === 0) {

        elemento.innerHTML =
            '<div class="api-vazio">' +
            'Nenhum registro cadastrado.' +
            '</div>';

        return;
    }


    const colunas =
        Object.keys(dados[0]);


    let html =
        '<div class="api-table-wrapper">' +
        '<table class="api-table">' +
        '<thead><tr>';


    colunas.forEach(
        coluna => {

            html +=
                '<th>' +
                formatarNome(coluna) +
                '</th>';
        }
    );


    html +=
        '</tr></thead><tbody>';


    dados.forEach(
        item => {

            html +=
                '<tr>';


            colunas.forEach(
                coluna => {

                    html +=
                        '<td>' +
                        formatarValor(
                            item[coluna]
                        ) +
                        '</td>';
                }
            );


            html +=
                '</tr>';
        }
    );


    html +=
        '</tbody></table></div>';


    elemento.innerHTML =
        html;
}


function formatarValor(valor) {

    if (
        valor === null ||
        valor === undefined
    ) {

        return "-";
    }


    if (
        typeof valor === "object"
    ) {

        if (valor.nome) {

            return escaparHtml(
                valor.nome
            );
        }


        if (valor.titulo) {

            return escaparHtml(
                valor.titulo
            );
        }


        if (valor.id) {

            return "ID " +
                escaparHtml(
                    valor.id
                );
        }


        return escaparHtml(
            JSON.stringify(valor)
        );
    }


    return escaparHtml(
        valor
    );
}


function formatarNome(nome) {

    const texto =
        nome
            .replace(
                /([A-Z])/g,
                " $1"
            )
            .replace(
                /_/g,
                " "
            );


    return (
        texto
            .charAt(0)
            .toUpperCase()
        +
        texto.slice(1)
    );
}


function fecharDados() {

    document
        .getElementById(
            "dadosApi"
        )
        .style
        .display = "none";
}


/* =====================================
   POST JSON
   ===================================== */

/* Cabeçalhos dos POSTs: JSON e o token CSRF do Spring Security. */
function cabecalhosJson() {

    const cabecalhos = {
        "Content-Type": "application/json; charset=UTF-8"
    };

    const token = document.querySelector('meta[name="_csrf"]');
    const nome = document.querySelector('meta[name="_csrf_header"]');

    if (token && nome) {
        cabecalhos[nome.content] = token.content;
    }

    return cabecalhos;
}


async function enviarJson(
    url,
    dados
) {

    const resposta =
        await fetch(
            url,
            {

                method: "POST",

                headers: cabecalhosJson(),

                body:
                    JSON.stringify(dados)
            }
        );


    const texto =
        await resposta.text();


    let resultado =
        null;


    if (texto.trim()) {

        try {

            resultado =
                JSON.parse(texto);

        } catch {

            resultado =
                texto;
        }
    }


    if (resposta.status === 401) {

        throw new Error(
            "Faça login para realizar esta ação (use \"Entrar\" no topo da página)."
        );
    }


    if (resposta.status === 403) {

        throw new Error(
            "Seu perfil não tem permissão para esta ação."
        );
    }


    if (!resposta.ok) {

        let mensagem =
            "Erro HTTP " +
            resposta.status;


        if (
            typeof resultado ===
            "string" &&
            resultado.trim()
        ) {

            mensagem =
                resultado;

        } else if (
            resultado &&
            resultado.message
        ) {

            mensagem =
                resultado.message;
        }


        throw new Error(
            mensagem
        );
    }


    return resultado;
}


/* =====================================
   CARREGAR LOCAIS
   ===================================== */

async function atualizarLocais() {

    try {

        const resposta =
            await fetch("/locais");


        if (!resposta.ok) {

            throw new Error(
                "Erro ao carregar locais."
            );
        }


        const locais =
            await resposta.json();


        const localChamado =
            document.getElementById(
                "localChamado"
            );


        const localEquipamento =
            document.getElementById(
                "localEquipamento"
            );


        localChamado.innerHTML =
            '<option value="">' +
            'Sem local' +
            '</option>';


        localEquipamento.innerHTML =
            '<option value="">' +
            'Selecione um local' +
            '</option>';


        locais.forEach(
            local => {

                const opcaoChamado =
                    document.createElement(
                        "option"
                    );


                opcaoChamado.value =
                    local.id;


                opcaoChamado.textContent =
                    local.nome +
                    " (ID " +
                    local.id +
                    ")";


                localChamado.appendChild(
                    opcaoChamado
                );


                const opcaoEquipamento =
                    document.createElement(
                        "option"
                    );


                opcaoEquipamento.value =
                    local.id;


                opcaoEquipamento.textContent =
                    local.nome +
                    " (ID " +
                    local.id +
                    ")";


                localEquipamento.appendChild(
                    opcaoEquipamento
                );
            }
        );


    } catch (erro) {

        console.error(
            "Erro ao carregar locais:",
            erro
        );
    }
}


/* =====================================
   ABRIR CHAMADO
   ===================================== */

document
    .getElementById(
        "formChamado"
    )
    .addEventListener(
        "submit",
        async function (evento) {

            evento.preventDefault();


            limparMensagem(
                "mensagemChamado"
            );


            const titulo =
                document
                    .getElementById(
                        "tituloChamado"
                    )
                    .value
                    .trim();


            const descricao =
                document
                    .getElementById(
                        "descricaoChamado"
                    )
                    .value
                    .trim();


            const prioridade =
                document
                    .getElementById(
                        "prioridadeChamado"
                    )
                    .value;


            const localId =
                document
                    .getElementById(
                        "localChamado"
                    )
                    .value;


            const chamado = {

                titulo:
                titulo,

                descricao:
                descricao,

                prioridade:
                prioridade
            };


            if (localId) {

                chamado.local = {

                    id:
                        Number(localId)
                };
            }


            try {

                const criado =
                    await enviarJson(
                        "/chamados",
                        chamado
                    );


                const mensagem =
                    criado &&
                    criado.id
                        ? "Chamado #" +
                        criado.id +
                        " aberto com sucesso."
                        : "Chamado aberto com sucesso.";


                mostrarMensagem(
                    "mensagemChamado",
                    mensagem,
                    true
                );


                document
                    .getElementById(
                        "formChamado"
                    )
                    .reset();


                /*
                 * Atualiza o dashboard.
                 */
                setTimeout(
                    function () {

                        window.location.reload();

                    },
                    1000
                );


            } catch (erro) {

                mostrarMensagem(
                    "mensagemChamado",
                    erro.message,
                    false
                );
            }
        }
    );


/* =====================================
   BUSCAR CHAMADO POR ID
   ===================================== */

document
    .getElementById(
        "formBuscarChamado"
    )
    .addEventListener(
        "submit",
        async function (evento) {

            evento.preventDefault();


            const id =
                document
                    .getElementById(
                        "buscarChamadoId"
                    )
                    .value;


            const resultado =
                document.getElementById(
                    "resultadoChamado"
                );


            const conteudo =
                document.getElementById(
                    "conteudoChamado"
                );


            /*
             * Limpa a busca anterior.
             */
            resultado.style.display =
                "none";


            conteudo.innerHTML =
                "";


            limparMensagem(
                "mensagemBusca"
            );


            try {

                const resposta =
                    await fetch(
                        "/chamados/" +
                        encodeURIComponent(id),
                        {
                            method: "GET",
                            cache: "no-store"
                        }
                    );


                /*
                 * IMPORTANTE:
                 * lê a resposta como texto,
                 * porque o backend pode devolver
                 * texto simples em caso de erro.
                 */
                const texto =
                    await resposta.text();


                /*
                 * Qualquer erro HTTP.
                 *
                 * Exemplo:
                 * 404
                 * Chamado não encontrado com id: 9999
                 */
                if (!resposta.ok) {

                    let mensagemErro =
                        texto.trim();


                    /*
                     * Caso Spring devolva JSON
                     * com uma propriedade message.
                     */
                    if (mensagemErro) {

                        try {

                            const jsonErro =
                                JSON.parse(
                                    mensagemErro
                                );


                            if (
                                jsonErro &&
                                jsonErro.message
                            ) {

                                mensagemErro =
                                    jsonErro.message;
                            }

                        } catch {

                            /*
                             * Era texto normal.
                             * Mantém o texto.
                             */
                        }
                    }


                    if (!mensagemErro) {

                        mensagemErro =
                            "Chamado não encontrado.";
                    }


                    mostrarMensagem(
                        "mensagemBusca",
                        mensagemErro,
                        false
                    );


                    return;
                }


                /*
                 * Resposta 200 mas vazia.
                 */
                if (!texto.trim()) {

                    mostrarMensagem(
                        "mensagemBusca",
                        "Chamado não encontrado.",
                        false
                    );

                    return;
                }


                /*
                 * Resposta válida.
                 */
                let chamado;


                try {

                    chamado =
                        JSON.parse(texto);

                } catch {

                    mostrarMensagem(
                        "mensagemBusca",
                        "Resposta inválida recebida do servidor.",
                        false
                    );

                    return;
                }


                if (
                    !chamado ||
                    chamado.id === null ||
                    chamado.id === undefined
                ) {

                    mostrarMensagem(
                        "mensagemBusca",
                        "Chamado não encontrado.",
                        false
                    );

                    return;
                }


                let local =
                    "-";


                if (
                    chamado.local &&
                    chamado.local.nome
                ) {

                    local =
                        chamado.local.nome;
                }


                conteudo.innerHTML =

                    '<div class="resultado-linha">' +

                    '<strong>ID:</strong> ' +

                    escaparHtml(
                        chamado.id
                    ) +

                    '</div>' +


                    '<div class="resultado-linha">' +

                    '<strong>Título:</strong> ' +

                    escaparHtml(
                        chamado.titulo ||
                        "-"
                    ) +

                    '</div>' +


                    '<div class="resultado-linha">' +

                    '<strong>Descrição:</strong> ' +

                    escaparHtml(
                        chamado.descricao ||
                        "-"
                    ) +

                    '</div>' +


                    '<div class="resultado-linha">' +

                    '<strong>Prioridade:</strong> ' +

                    escaparHtml(
                        chamado.prioridade ||
                        "-"
                    ) +

                    '</div>' +


                    '<div class="resultado-linha">' +

                    '<strong>Status:</strong> ' +

                    escaparHtml(
                        chamado.status ||
                        "-"
                    ) +

                    '</div>' +


                    '<div class="resultado-linha">' +

                    '<strong>Local:</strong> ' +

                    escaparHtml(
                        local
                    ) +

                    '</div>';


                resultado.style.display =
                    "block";


            } catch (erro) {

                mostrarMensagem(
                    "mensagemBusca",
                    "Erro ao buscar chamado: " +
                    erro.message,
                    false
                );
            }
        }
    );


/* =====================================
   CADASTRAR LOCAL
   ===================================== */

document
    .getElementById(
        "formLocal"
    )
    .addEventListener(
        "submit",
        async function (evento) {

            evento.preventDefault();


            limparMensagem(
                "mensagemLocal"
            );


            const nome =
                document
                    .getElementById(
                        "nomeLocal"
                    )
                    .value
                    .trim();


            try {

                const criado =
                    await enviarJson(
                        "/locais",
                        {
                            nome:
                            nome
                        }
                    );


                const nomeCriado =
                    criado &&
                    criado.nome
                        ? criado.nome
                        : nome;


                mostrarMensagem(
                    "mensagemLocal",
                    'Local "' +
                    nomeCriado +
                    '" cadastrado com sucesso.',
                    true
                );


                document
                    .getElementById(
                        "formLocal"
                    )
                    .reset();


                /*
                 * Atualiza os dois selects
                 * automaticamente.
                 */
                await atualizarLocais();


            } catch (erro) {

                mostrarMensagem(
                    "mensagemLocal",
                    erro.message,
                    false
                );
            }
        }
    );


/* =====================================
   CADASTRAR EQUIPAMENTO
   ===================================== */

document
    .getElementById(
        "formEquipamento"
    )
    .addEventListener(
        "submit",
        async function (evento) {

            evento.preventDefault();


            limparMensagem(
                "mensagemEquipamento"
            );


            const nome =
                document
                    .getElementById(
                        "nomeEquipamento"
                    )
                    .value
                    .trim();


            const marca =
                document
                    .getElementById(
                        "marcaEquipamento"
                    )
                    .value
                    .trim();


            const numeroSerie =
                document
                    .getElementById(
                        "serieEquipamento"
                    )
                    .value
                    .trim();


            const localId =
                document
                    .getElementById(
                        "localEquipamento"
                    )
                    .value;


            if (!localId) {

                mostrarMensagem(
                    "mensagemEquipamento",
                    "Selecione um local.",
                    false
                );

                return;
            }


            const equipamento = {

                nome:
                nome,

                marca:
                marca,

                numeroSerie:
                numeroSerie,

                local: {

                    id:
                        Number(localId)
                }
            };


            try {

                const criado =
                    await enviarJson(
                        "/equipamentos",
                        equipamento
                    );


                const mensagem =
                    criado &&
                    criado.id
                        ? "Equipamento #" +
                        criado.id +
                        " cadastrado com sucesso."
                        : "Equipamento cadastrado com sucesso.";


                mostrarMensagem(
                    "mensagemEquipamento",
                    mensagem,
                    true
                );


                document
                    .getElementById(
                        "formEquipamento"
                    )
                    .reset();


            } catch (erro) {

                mostrarMensagem(
                    "mensagemEquipamento",
                    erro.message,
                    false
                );
            }
        }
    );


/* =====================================
   INICIALIZAÇÃO
   ===================================== */

atualizarLocais();
