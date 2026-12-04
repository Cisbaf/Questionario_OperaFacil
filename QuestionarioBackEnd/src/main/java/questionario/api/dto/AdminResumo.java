package questionario.api.dto;

import questionario.domain.enums.StatusQuestionario;

import java.time.LocalDateTime;

/**
 * Uma linha da lista do admin. {@code blocosSalvos}: blocos com alguma gravacao; {@code blocosCompletos}: salvos e sem
 * nenhuma pendencia. {@code municipioRepetido}: outro questionario traz o mesmo municipio. {@code totais}: pacientes e
 * valores (dos editais) informados ate agora.
 */
public record AdminResumo(
        String publicId,
        String municipio,
        StatusQuestionario status,
        int blocosSalvos,
        int blocosCompletos,
        int totalBlocos,
        int pendencias,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm,
        LocalDateTime enviadoEm,
        boolean municipioRepetido,
        boolean semMunicipio,
        Totais totais) {
}
