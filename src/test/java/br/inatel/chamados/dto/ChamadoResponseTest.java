package br.inatel.chamados.dto;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Equipamento;
import br.inatel.chamados.model.Local;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.Usuario;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChamadoResponseTest {

    @Test
    void resumeVinculosSemDadosPessoais() {
        Local lab = new Local("Lab");
        lab.setId(1L);
        Equipamento projetor = new Equipamento();
        projetor.setId(5L);
        projetor.setNome("Projetor");
        projetor.setMarca("Epson");
        projetor.setNumeroSerie("EP-1");
        projetor.setLocal(lab);

        Chamado chamado = new Chamado("Projetor", "Sem imagem", Prioridade.ALTA);
        chamado.setSolicitante(new Usuario(7L, "Maria", "maria@teste.com", "hash", "SOLICITANTE"));
        chamado.setTecnico(new Usuario(8L, "Felipe", "felipe@teste.com", "hash", "TECNICO"));
        chamado.setLocal(lab);
        chamado.setEquipamento(projetor);

        ChamadoResponse resposta = ChamadoResponse.de(chamado);

        assertEquals(new UsuarioResumo(7L, "Maria"), resposta.solicitante());
        assertEquals(new UsuarioResumo(8L, "Felipe"), resposta.tecnico());
        assertEquals(new LocalResumo(1L, "Lab"), resposta.local());
        assertEquals(new EquipamentoResumo(5L, "Projetor", "Epson", "EP-1"), resposta.equipamento());
    }

    @Test
    void vinculosAusentesFicamNulos() {
        ChamadoResponse resposta = ChamadoResponse.de(new Chamado("Projetor", "Sem imagem", Prioridade.BAIXA));

        assertNull(resposta.solicitante());
        assertNull(resposta.tecnico());
        assertNull(resposta.local());
        assertNull(resposta.equipamento());
    }
}
