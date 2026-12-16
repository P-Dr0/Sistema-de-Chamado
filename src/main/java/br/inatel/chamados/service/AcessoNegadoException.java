package br.inatel.chamados.service;

/** O usuário está logado, mas a regra de negócio não permite a operação (HTTP 403). */
public class AcessoNegadoException extends RuntimeException {

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
