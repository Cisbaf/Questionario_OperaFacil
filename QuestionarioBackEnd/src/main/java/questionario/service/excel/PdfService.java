package questionario.service.excel;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.HeaderFooter;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import questionario.domain.enums.StatusQuestionario;
import questionario.exception.ConflictException;
import questionario.service.AdminService;
import questionario.service.FiltroStatus;
import questionario.service.excel.ExcelService.Arquivo;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;

/**
 * PDF das mesmas tabelas do Excel (um municipio ou o consolidado): A4 deitado, cada tabela com o seu titulo, uma
 * embaixo da outra. As fontes padrao do PDF cobrem os acentos do portugues.
 */
@Service
@RequiredArgsConstructor
public class PdfService {

    public static final String TIPO = "application/pdf";
    private static final Color DESTAQUE = new Color(0x8B, 0x2A, 0x21);
    private static final Color CINZA = new Color(0xF6, 0xF4, 0xEC);

    private final AdminService admin;

    @Transactional(readOnly = true)
    public Arquivo porMunicipio(String publicId) {
        return gerar(Documentos.porMunicipio(admin.ler(publicId)));
    }

    /** Comprovante público de uma resposta ENVIADA (quem tem o link). Rascunho dá 409: ainda não há o que comprovar. */
    @Transactional(readOnly = true)
    public Arquivo comprovante(String publicId) {
        AdminService.Lido lido = admin.ler(publicId);
        if (lido.questionario().getStatus() != StatusQuestionario.ENVIADO) {
            throw new ConflictException("O comprovante fica disponível depois do envio");
        }
        return gerar(Documentos.comprovante(lido));
    }

    @Transactional(readOnly = true)
    public Arquivo consolidado(FiltroStatus filtro) {
        return gerar(Documentos.consolidado(admin.lerPara(filtro), admin.municipiosRepetidos(), filtro.name()).paraPdf());
    }

    private Arquivo gerar(Documentos doc) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document pdf = new Document(new com.lowagie.text.Rectangle(PageSize.A4.getHeight(), PageSize.A4.getWidth()), 28, 28, 32, 36);
        try {
            PdfWriter.getInstance(pdf, out);
            Font rodape = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);
            HeaderFooter footer = new HeaderFooter(new Phrase("CISBAF · " + doc.titulo() + " · página ", rodape), true);
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setBorder(Rectangle.NO_BORDER);
            pdf.setFooter(footer);
            pdf.open();

            pdf.add(new Paragraph(doc.titulo(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, DESTAQUE)));
            Paragraph sub = new Paragraph(doc.subtitulo(), FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY));
            sub.setSpacingAfter(10);
            pdf.add(sub);

            for (Tabela t : doc.tabelas()) {
                Paragraph titulo = new Paragraph(t.aba(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, DESTAQUE));
                titulo.setSpacingBefore(14);
                titulo.setSpacingAfter(4);
                titulo.setKeepTogether(true);
                pdf.add(titulo);
                pdf.add(tabela(t));
            }
        } catch (DocumentException e) {
            throw new IllegalStateException("Não foi possível gerar o PDF", e);
        } finally {
            if (pdf.isOpen()) pdf.close();
        }
        return new Arquivo(out.toByteArray(), doc.nomeArquivo() + ".pdf");
    }

    private static PdfPTable tabela(Tabela t) {
        int n = Math.max(1, t.colunas().size());
        PdfPTable tabela = new PdfPTable(n);
        tabela.setWidthPercentage(100);
        tabela.setHeaderRows(1);
        // Sem este respiro a tabela sobe por cima da parte de baixo do título dela.
        tabela.setSpacingBefore(6);
        try {
            tabela.setWidths(larguras(t, n));
        } catch (DocumentException e) {
            throw new IllegalStateException(e);
        }
        // Tabelas largas (a matriz procedimento x municipio) usam letra menor para caber no A4 deitado.
        float tamanho = n > 14 ? 6f : n > 9 ? 7f : 8f;
        Font cab = FontFactory.getFont(FontFactory.HELVETICA_BOLD, tamanho, Color.WHITE);
        Font corpo = FontFactory.getFont(FontFactory.HELVETICA, tamanho, Color.BLACK);
        for (String coluna : t.colunas()) {
            PdfPCell cell = new PdfPCell(new Phrase(coluna, cab));
            cell.setBackgroundColor(DESTAQUE);
            cell.setPadding(4);
            tabela.addCell(cell);
        }
        List<List<Object>> linhas = t.linhas();
        if (linhas.isEmpty()) {
            PdfPCell vazio = new PdfPCell(new Phrase("Nenhuma linha preenchida.", FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, Color.GRAY)));
            vazio.setColspan(n);
            vazio.setPadding(4);
            tabela.addCell(vazio);
        }
        for (int i = 0; i < linhas.size(); i++) {
            List<Object> linha = linhas.get(i);
            for (int c = 0; c < n; c++) {
                Object v = c < linha.size() ? linha.get(c) : null;
                PdfPCell cell = new PdfPCell(new Phrase(Formato.valor(v), corpo));
                cell.setPadding(n > 14 ? 2 : 4);
                if (i % 2 == 1) cell.setBackgroundColor(CINZA);
                if (v instanceof Number || v instanceof Reais) cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                tabela.addCell(cell);
            }
        }
        return tabela;
    }

    /** Largura relativa de cada coluna: proporcional ao texto mais comum dela (nomes de procedimento ficam largos). */
    private static float[] larguras(Tabela t, int n) {
        float[] w = new float[n];
        for (int c = 0; c < n; c++) {
            // Nenhuma coluna mais estreita que a maior palavra do cabeçalho: senão "Município" quebra em "Municípi/o".
            int palavra = 0;
            for (String p : t.colunas().get(c).split("\\s+")) palavra = Math.max(palavra, p.length());
            int maior = Math.max(palavra + 1, Math.min(t.colunas().get(c).length(), 14));
            long soma = 0;
            for (List<Object> linha : t.linhas()) {
                soma += c < linha.size() ? Formato.valor(linha.get(c)).length() : 0;
            }
            int media = t.linhas().isEmpty() ? 0 : (int) (soma / t.linhas().size());
            w[c] = Math.max(4, Math.min(40, Math.max(maior, media)));
        }
        return w;
    }
}
