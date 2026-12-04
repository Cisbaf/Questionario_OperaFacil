package questionario.api.dto.bloco;

import jakarta.validation.constraints.NotNull;

/** Uma linha das tabelas de adultos e crianças: o procedimento (SIGTAP) e quantos pacientes aguardam. Vazio = zero. */
public record ItemFila(
        @NotNull(message = "Informe o procedimento") @Sigtap String sigtap,
        @Contagem Integer quantidade) {
}
