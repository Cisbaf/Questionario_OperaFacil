package questionario.api.dto;

import questionario.domain.Levantamento;

import java.time.LocalDate;
import java.util.List;

/** Capa do levantamento e a lista de municípios que podem responder. Prazo nulo = "a definir". O id interno não sai. */
public record LevantamentoResponse(
        String titulo,
        String chamada,
        LocalDate prazoDevolucao,
        String enviarPara,
        List<String> municipios) {

    public static LevantamentoResponse from(Levantamento levantamento, List<String> municipios) {
        return new LevantamentoResponse(
                levantamento.getTitulo(),
                levantamento.getChamada(),
                levantamento.getPrazoDevolucao(),
                levantamento.getEnviarPara(),
                municipios);
    }
}
