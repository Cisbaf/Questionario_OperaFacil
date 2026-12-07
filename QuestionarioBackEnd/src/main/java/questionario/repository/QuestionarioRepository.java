package questionario.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import questionario.domain.Levantamento;
import questionario.domain.Questionario;
import questionario.domain.enums.StatusQuestionario;

import java.util.List;
import java.util.Optional;

public interface QuestionarioRepository extends JpaRepository<Questionario, Long> {

    Optional<Questionario> findByPublicId(String publicId);

    List<Questionario> findByLevantamentoAndStatus(Levantamento levantamento, StatusQuestionario status);
}
