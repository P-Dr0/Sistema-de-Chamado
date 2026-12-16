package br.inatel.chamados.model;

public enum StatusChamado {

    ABERTO("Aberto"),
    EM_ANDAMENTO("Em andamento"),
    RESOLVIDO("Resolvido"),
    FECHADO("Fechado");

    private final String rotulo;

    StatusChamado(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Nome para exibir nas telas. A API continua usando o nome da constante. */
    public String getRotulo() {
        return rotulo;
    }
}
