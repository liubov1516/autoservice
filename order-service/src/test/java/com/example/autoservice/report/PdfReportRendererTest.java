package com.example.autoservice.report;

import com.example.autoservice.common.dto.OrderStatus;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Без Spring: справжні FreeMarker, openhtmltopdf і вбудований шрифт
class PdfReportRendererTest {

    private final ReportProperties props = ReportTestSupport.props();
    private final PdfReportRenderer renderer = new PdfReportRenderer(new ReportFonts(props));
    private final ReportViewFactory views = new ReportViewFactory(ReportTestSupport.clock(), props);

    private static String text(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    @Test
    void orderDocumentIsValidPdfWithReadableCyrillic() throws IOException {
        byte[] pdf = renderer.render("order-document.ftlx",
                views.orderDocument(ReportTestSupport.order(7, "6000", OrderStatus.NEW)));

        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        String text = text(pdf);
        assertThat(text).contains("Іваненко Іван").contains("RO-000007").contains("Знижка 5%");
        // спецсимволи в даних екрануються, а не ламають розмітку
        assertThat(text).contains("Заміна масла & фільтра <ТО>");
    }

    @Test
    void adminReportHasPageNumbersAndRepeatsHeaderOnEveryPage() throws IOException {
        var orders = java.util.stream.LongStream.rangeClosed(1, 120)
                .mapToObj(i -> ReportTestSupport.order(i, "100", OrderStatus.DONE)).toList();

        byte[] pdf = renderer.render("orders-report.ftlx", views.ordersReport(orders, null));

        try (PDDocument doc = Loader.loadPDF(pdf)) {
            assertThat(doc.getNumberOfPages()).isGreaterThan(1);
            PDFTextStripper stripper = new PDFTextStripper();
            for (int page = 1; page <= doc.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String t = stripper.getText(doc);
                assertThat(t).contains("Клієнт").contains("Сторінка " + page + " з " + doc.getNumberOfPages());
            }
        }
    }

    @Test
    void templateWithMissingVariableFailsInsteadOfProducingDocument() {
        assertThatThrownBy(() -> renderer.render("broken-variable.ftlx",
                views.orderDocument(ReportTestSupport.order(1, "100", OrderStatus.NEW))))
                .isInstanceOf(ReportGenerationException.class);
    }

    @Test
    void malformedMarkupFailsInsteadOfProducingDocument() {
        assertThatThrownBy(() -> renderer.render("broken-xml.ftlx", List.of()))
                .isInstanceOf(ReportGenerationException.class);
    }

    @Test
    void unknownTemplateFails() {
        assertThatThrownBy(() -> renderer.render("nope.ftlx", List.of()))
                .isInstanceOf(ReportGenerationException.class);
    }
}
