package br.inatel.chamados.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RotulosTest {

    @Test
    void statusTemRotulosLegiveis() {
        assertEquals("Aberto", StatusChamado.ABERTO.getRotulo());
        assertEquals("Em andamento", StatusChamado.EM_ANDAMENTO.getRotulo());
        assertEquals("Resolvido", StatusChamado.RESOLVIDO.getRotulo());
        assertEquals("Fechado", StatusChamado.FECHADO.getRotulo());
    }

    @Test
    void prioridadesTemRotulosComAcento() {
        assertEquals("Baixa", Prioridade.BAIXA.getRotulo());
        assertEquals("Média", Prioridade.MEDIA.getRotulo());
        assertEquals("Alta", Prioridade.ALTA.getRotulo());
    }
}
