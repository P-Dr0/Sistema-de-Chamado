package br.inatel.chamados.dto;

import br.inatel.chamados.model.Equipamento;

public record EquipamentoResumo(Long id, String nome, String marca, String numeroSerie) {

    public static EquipamentoResumo de(Equipamento equipamento) {
        return equipamento == null ? null : new EquipamentoResumo(
                equipamento.getId(), equipamento.getNome(), equipamento.getMarca(), equipamento.getNumeroSerie());
    }
}
