package questionario.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import questionario.domain.enums.StatusLevantamento;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A "rodada" do levantamento: guarda os campos da capa (chamada, título, prazo de devolução e contato). Os valores vêm
 * das propriedades {@code app.levantamento.*}; não há tela de edição.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "levantamentos")
public class Levantamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(length = 100)
    private String chamada;

    private LocalDate prazoDevolucao;

    @Column(length = 200)
    private String enviarPara;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusLevantamento status = StatusLevantamento.ABERTO;

    public Levantamento(String titulo, String chamada, LocalDate prazoDevolucao, String enviarPara) {
        atualizarCapa(titulo, chamada, prazoDevolucao, enviarPara);
    }

    public void atualizarCapa(String titulo, String chamada, LocalDate prazoDevolucao, String enviarPara) {
        this.titulo = Objects.requireNonNull(titulo);
        this.chamada = chamada;
        this.prazoDevolucao = prazoDevolucao;
        this.enviarPara = enviarPara;
    }

    public void encerrar() {
        this.status = StatusLevantamento.ENCERRADO;
    }
}
