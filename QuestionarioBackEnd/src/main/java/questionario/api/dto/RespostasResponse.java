package questionario.api.dto;

import questionario.api.dto.bloco.Bloco1Dados;
import questionario.api.dto.bloco.Bloco2Dados;
import questionario.api.dto.bloco.Bloco3Dados;
import questionario.api.dto.bloco.Bloco4Dados;
import questionario.api.dto.bloco.Bloco5Dados;
import questionario.domain.Questionario;
import questionario.domain.enums.StatusQuestionario;

import java.time.LocalDateTime;

/** Todas as respostas de um questionário de uma vez (revisão no site e visualização do admin), com os totais. */
public record RespostasResponse(
        String publicId,
        StatusQuestionario status,
        LocalDateTime criadoEm,
        LocalDateTime enviadoEm,
        Bloco1Dados bloco1,
        Bloco2Dados bloco2,
        Bloco3Dados bloco3,
        Bloco4Dados bloco4,
        Bloco5Dados bloco5,
        Totais totais) {

    public static RespostasResponse de(Questionario q, Bloco1Dados b1, Bloco2Dados b2, Bloco3Dados b3, Bloco4Dados b4,
                                       Bloco5Dados b5) {
        return new RespostasResponse(q.getPublicId(), q.getStatus(), q.getCriadoEm(), q.getEnviadoEm(),
                b1, b2, b3, b4, b5, Totais.de(b2, b3, b4));
    }
}
