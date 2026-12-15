package br.inatel.chamados.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import br.inatel.chamados.model.Equipamento;
import br.inatel.chamados.model.Local;
import br.inatel.chamados.repository.EquipamentoRepository;
import br.inatel.chamados.repository.LocalRepository;

@ExtendWith(MockitoExtension.class)
class EquipamentoServiceTest {

    // TESTE COM MOCK
    @Mock
    private EquipamentoRepository equipamentoRepository;

    @Mock
    private LocalRepository localRepository;

    @InjectMocks
    private EquipamentoService equipamentoService;

    private static Local local(Long id, String nome) {
        Local local = new Local(nome);
        local.setId(id);
        return local;
    }

    private static Equipamento equipamento(String nome, String numeroSerie, Local local) {
        Equipamento equipamento = new Equipamento();
        equipamento.setNome(nome);
        equipamento.setMarca("Epson");
        equipamento.setNumeroSerie(numeroSerie);
        equipamento.setLocal(local);
        return equipamento;
    }

    private void salvarDevolvendoComId() {
        when(equipamentoRepository.save(any(Equipamento.class))).thenAnswer(invocation -> {
            Equipamento salvo = invocation.getArgument(0);
            salvo.setId(10L);
            return salvo;
        });
    }

    @Test
    void deveSalvarEquipamentoMantendoLocalAssociado() {
        Local local = local(1L, "Sala 101");
        Equipamento equipamento = equipamento("Projetor", "SN123", local);
        when(localRepository.findById(1L)).thenReturn(Optional.of(local));
        salvarDevolvendoComId();

        Equipamento resultado = equipamentoService.criar(equipamento);

        assertEquals(10L, resultado.getId());
        assertEquals("SN123", resultado.getNumeroSerie());
        assertSame(local, resultado.getLocal());
        verify(equipamentoRepository).save(equipamento);
    }

    @Test
    void deveUsarOLocalCadastradoNoBancoEAparaTextos() {
        Local localDoBanco = local(1L, "Sala 101");
        Equipamento equipamento = equipamento("  Projetor ", " SN123 ", local(1L, null));
        equipamento.setMarca("   ");
        when(localRepository.findById(1L)).thenReturn(Optional.of(localDoBanco));
        salvarDevolvendoComId();

        Equipamento resultado = equipamentoService.criar(equipamento);

        assertSame(localDoBanco, resultado.getLocal());
        assertEquals("Projetor", resultado.getNome());
        assertEquals("SN123", resultado.getNumeroSerie());
        assertNull(resultado.getMarca());
    }

    @Test
    void deveRecusarEquipamentoNulo() {
        assertThrows(IllegalArgumentException.class, () -> equipamentoService.criar(null));
    }

    @Test
    void deveRecusarNomeEmBranco() {
        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> equipamentoService.criar(equipamento(" ", "SN123", local(1L, "Sala"))));

        assertEquals("Nome do equipamento é obrigatório.", erro.getMessage());
        verify(equipamentoRepository, never()).save(any());
    }

    @Test
    void deveRecusarNumeroDeSerieAusente() {
        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> equipamentoService.criar(equipamento("Projetor", null, local(1L, "Sala"))));

        assertEquals("Número de série do equipamento é obrigatório.", erro.getMessage());
        verify(equipamentoRepository, never()).save(any());
    }

    @Test
    void deveRecusarEquipamentoSemLocal() {
        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> equipamentoService.criar(equipamento("Projetor", "SN123", null)));

        assertEquals("Local do equipamento é obrigatório.", erro.getMessage());
    }

    @Test
    void deveRecusarLocalSemId() {
        assertThrows(IllegalArgumentException.class,
                () -> equipamentoService.criar(equipamento("Projetor", "SN123", new Local("Sala"))));
    }

    @Test
    void deveRecusarLocalInexistente() {
        when(localRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> equipamentoService.criar(equipamento("Projetor", "SN123", local(99L, null))));

        assertEquals("Local não encontrado com id: 99", erro.getMessage());
        verify(equipamentoRepository, never()).save(any());
    }
}
