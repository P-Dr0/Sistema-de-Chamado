package br.inatel.chamados.model;

public enum Prioridade {

    BAIXA("Baixa"),
    MEDIA("Média"),
    ALTA("Alta");

    private final String rotulo;

    Prioridade(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Nome para exibir nas telas. A API continua usando o nome da constante. */
    public String getRotulo() {
        return rotulo;
    }
}
