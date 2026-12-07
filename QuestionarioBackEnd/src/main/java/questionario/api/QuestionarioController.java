package questionario.api;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import questionario.api.dto.QuestionarioResponse;
import questionario.domain.Questionario;
import questionario.security.IpDoCliente;
import questionario.security.LimiteDeCriacao;
import questionario.service.QuestionarioService;
import questionario.service.excel.ExcelService;
import questionario.service.excel.PdfService;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/questionarios")
@RequiredArgsConstructor
public class QuestionarioController {

    private final QuestionarioService service;
    private final LimiteDeCriacao limite;
    private final PdfService pdf;

    /**
     * Cria um questionário vazio e devolve o publicId (o link é montado pelo front). 409 se não houver levantamento
     * aberto; 429 se o mesmo IP já iniciou questionários demais na última hora (ver LimiteDeCriacao).
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuestionarioResponse iniciar(HttpServletRequest request) {
        limite.registrar(IpDoCliente.de(request));
        return resposta(service.iniciar());
    }

    /** Cabeçalho do questionário e a situação (versão e data) de cada bloco no servidor. */
    @GetMapping("/{publicId}")
    public QuestionarioResponse buscar(@PathVariable String publicId) {
        return resposta(service.buscar(publicId));
    }

    /** Comprovante em PDF de uma resposta já enviada, para o município guardar. 409 enquanto for rascunho. */
    @GetMapping("/{publicId}/comprovante")
    public ResponseEntity<byte[]> comprovante(@PathVariable String publicId) {
        ExcelService.Arquivo a = pdf.comprovante(publicId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(PdfService.TIPO))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(a.nome(), StandardCharsets.UTF_8).build().toString())
                .body(a.bytes());
    }

    private QuestionarioResponse resposta(Questionario questionario) {
        return QuestionarioResponse.from(questionario, service.situacaoDosBlocos(questionario));
    }
}
