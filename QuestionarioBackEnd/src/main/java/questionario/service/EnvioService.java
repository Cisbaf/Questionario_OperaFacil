package questionario.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import questionario.api.dto.Pendencia;
import questionario.api.dto.QuestionarioResponse;
import questionario.api.dto.RespostasResponse;
import questionario.api.dto.bloco.Bloco1Dados;
import questionario.api.dto.bloco.Bloco2Dados;
import questionario.api.dto.bloco.Bloco3Dados;
import questionario.api.dto.bloco.Bloco4Dados;
import questionario.api.dto.bloco.Bloco5Dados;
import questionario.domain.Questionario;
import questionario.domain.enums.StatusQuestionario;
import questionario.exception.EnvioIncompletoException;
import questionario.repository.QuestionarioRepository;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Revisão (todas as respostas e pendências) e envio final do questionário. */
@Service
@RequiredArgsConstructor
public class EnvioService {

    private final QuestionarioService questionarios;
    private final QuestionarioRepository repository;
    private final BlocosJsonService blocos;

    @Transactional(readOnly = true)
    public RespostasResponse respostas(String publicId) {
        return respostas(questionarios.buscar(publicId));
    }

    @Transactional(readOnly = true)
    public RespostasResponse respostas(Questionario q) {
        return RespostasResponse.de(q,
                blocos.lerDoQuestionario(q, 1, Bloco1Dados.class, Bloco1Dados::vazio),
                blocos.lerDoQuestionario(q, 2, Bloco2Dados.class, Bloco2Dados::vazio),
                blocos.lerDoQuestionario(q, 3, Bloco3Dados.class, Bloco3Dados::vazio),
                blocos.lerDoQuestionario(q, 4, Bloco4Dados.class, Bloco4Dados::vazio),
                blocos.lerDoQuestionario(q, 5, Bloco5Dados.class, Bloco5Dados::vazio));
    }

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    /** Tudo que impede o envio, na ordem dos blocos, incluindo município que já enviou. Lista vazia = pode enviar. */
    @Transactional(readOnly = true)
    public List<Pendencia> pendencias(String publicId) {
        Questionario q = questionarios.buscar(publicId);
        return pendenciasParaEnviar(q, respostas(q));
    }

    /**
     * As pendências do formulário e, se este questionário ainda é rascunho, a de município repetido: o mesmo município
     * já tem outra resposta ENVIADA neste levantamento. Sem essa trava o consolidado somaria as duas filas.
     */
    private List<Pendencia> pendenciasParaEnviar(Questionario q, RespostasResponse r) {
        List<Pendencia> lista = pendencias(r);
        String chave = NomeDeMunicipio.chave(r.bloco1().municipio());
        if (q.getStatus() == StatusQuestionario.ENVIADO || chave.isEmpty()) return lista;
        repository.findByLevantamentoAndStatus(q.getLevantamento(), StatusQuestionario.ENVIADO).stream()
                .filter(outro -> !outro.getId().equals(q.getId()))
                .filter(outro -> chave.equals(NomeDeMunicipio.chave(
                        blocos.lerDoQuestionario(outro, 1, Bloco1Dados.class, Bloco1Dados::vazio).municipio())))
                .findFirst()
                .ifPresent(outro -> lista.add(0, Pendencia.duplicidade(1, "municipio",
                        "Já existe uma resposta enviada para " + r.bloco1().municipio().strip()
                                + (outro.getEnviadoEm() == null ? "" : " em " + outro.getEnviadoEm().format(DATA_HORA))
                                + ". Se ela precisa ser corrigida, fale com a Diretoria Técnica do CISBAF antes de enviar"
                                + " de novo.")));
        return lista;
    }

    static List<Pendencia> pendencias(RespostasResponse r) {
        List<Pendencia> lista = new ArrayList<>();
        lista.addAll(r.bloco1().pendencias());
        lista.addAll(r.bloco2().pendencias());
        lista.addAll(r.bloco3().pendencias());
        lista.addAll(r.bloco4().pendencias());
        lista.addAll(r.bloco5().pendencias());
        return lista;
    }

    /**
     * Envio definitivo: confere tudo de novo no servidor (o front só esconde o botão), marca como ENVIADO e grava a
     * data. Com pendências (inclusive município que já enviou), 409 ENVIO_INCOMPLETO e nada muda. Enviar duas vezes dá
     * 409 QUESTIONARIO_ENVIADO.
     */
    @Transactional
    public QuestionarioResponse enviar(String publicId) {
        Questionario q = questionarios.buscar(publicId);
        ControleDeVersao.exigirRascunho(q);
        List<Pendencia> pendencias = pendenciasParaEnviar(q, respostas(q));
        if (!pendencias.isEmpty()) {
            Map<String, String> campos = new LinkedHashMap<>();
            pendencias.forEach(p -> campos.putIfAbsent("bloco" + p.bloco() + "." + p.campo(), p.mensagem()));
            throw new EnvioIncompletoException(campos);
        }
        q.marcarComoEnviado();
        repository.save(q);
        return QuestionarioResponse.from(q, questionarios.situacaoDosBlocos(q));
    }
}
