package questionario.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import questionario.domain.catalogo.Catalogo;
import questionario.domain.catalogo.Edital;
import questionario.domain.catalogo.Procedimento;

import java.math.BigDecimal;
import java.util.List;

/** Tabela de procedimentos e valores dos editais (pública). A tela monta as tabelas dos Blocos 2 e 3 a partir daqui. */
@RestController
@RequestMapping("/api/catalogo")
public class CatalogoController {

    public record ProcedimentoResponse(String grupo, String sigtap, String sigtapFormatado, String nome, BigDecimal valor) {
        static ProcedimentoResponse de(Procedimento p) {
            return new ProcedimentoResponse(p.grupo(), p.sigtap(), p.sigtapFormatado(), p.nome(), p.valor());
        }
    }

    public record EditalResponse(Edital edital, String nome, String publico, String referencia,
                                 List<ProcedimentoResponse> procedimentos) {
        static EditalResponse de(Edital e) {
            return new EditalResponse(e, e.nome(), e.publico(), e.referencia(),
                    Catalogo.doEdital(e).stream().map(ProcedimentoResponse::de).toList());
        }
    }

    public record CatalogoResponse(EditalResponse adulto, EditalResponse pediatrico) {
    }

    @GetMapping
    public CatalogoResponse catalogo() {
        return new CatalogoResponse(EditalResponse.de(Edital.ADULTO), EditalResponse.de(Edital.PEDIATRICO));
    }
}
