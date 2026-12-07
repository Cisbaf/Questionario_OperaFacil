package questionario.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import questionario.api.dto.BlocoSituacaoResponse;
import questionario.domain.Levantamento;
import questionario.domain.Questionario;
import questionario.exception.ConflictException;
import questionario.repository.BlocoConteudoRepository;
import questionario.repository.QuestionarioRepository;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class QuestionarioService {

    public static final int TOTAL_BLOCOS = 5;

    private final QuestionarioRepository repository;
    private final LevantamentoService levantamentos;
    private final BlocoConteudoRepository blocosJson;

    /**
     * Cria um questionário vazio no levantamento aberto. O município ainda não é conhecido aqui: a trava de município
     * repetido fica no envio (EnvioService), e a lista do admin marca os rascunhos repetidos.
     */
    @Transactional
    public Questionario iniciar() {
        Levantamento levantamento = levantamentos.aberto()
                .orElseThrow(() -> new ConflictException("Não há levantamento aberto para receber questionários"));
        return repository.save(new Questionario(levantamento));
    }

    /** Link errado, inexistente ou que não seja um UUID: todos dão a mesma resposta (404), sem pista do motivo. */
    @Transactional(readOnly = true)
    public Questionario buscar(String publicId) {
        return repository.findByPublicId(publicId)
                .orElseThrow(() -> new EntityNotFoundException("Questionário não encontrado"));
    }

    /** Situação dos 5 blocos no servidor (versão e data do último salvamento; nulo = ainda não salvo). */
    @Transactional(readOnly = true)
    public List<BlocoSituacaoResponse> situacaoDosBlocos(Questionario questionario) {
        List<BlocoSituacaoResponse> situacao = new ArrayList<>();
        for (int numero = 1; numero <= TOTAL_BLOCOS; numero++) {
            situacao.add(BlocoSituacaoResponse.naoSalvo(numero));
        }
        blocosJson.findByQuestionario(questionario).forEach(bloco -> {
            if (bloco.getNumero() >= 1 && bloco.getNumero() <= TOTAL_BLOCOS) {
                situacao.set(bloco.getNumero() - 1,
                        new BlocoSituacaoResponse(bloco.getNumero(), bloco.getVersion(), bloco.getAtualizadoEm()));
            }
        });
        return situacao;
    }
}
