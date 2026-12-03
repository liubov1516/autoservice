package com.example.autoservice.report;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import freemarker.cache.ClassTemplateLoader;
import freemarker.template.Configuration;
import freemarker.template.DefaultObjectWrapperBuilder;
import freemarker.template.Template;
import freemarker.template.TemplateExceptionHandler;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

// FreeMarker (шаблон -> XHTML) + openhtmltopdf (XHTML -> PDF).
// Увесь результат збирається в пам'яті й віддається ЛИШЕ після успіху: будь-яка помилка шаблону чи рендерингу
// перетворюється на ReportGenerationException, тому напівпорожнього файлу клієнт не отримає.
@Component
public class PdfReportRenderer {

    private final Configuration freemarker;
    private final ReportFonts fonts;

    public PdfReportRenderer(ReportFonts fonts) {
        this.fonts = fonts;
        Configuration cfg = new Configuration(Configuration.VERSION_2_3_32);
        cfg.setTemplateLoader(new ClassTemplateLoader(PdfReportRenderer.class.getClassLoader(), "templates/reports"));
        cfg.setDefaultEncoding("UTF-8");
        // помилка у шаблоні (відсутня змінна, синтаксис) - виняток, а не "порожнє місце" в документі
        cfg.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        cfg.setLogTemplateExceptions(false);
        cfg.setWrapUncheckedExceptions(true);
        DefaultObjectWrapperBuilder wrapper = new DefaultObjectWrapperBuilder(Configuration.VERSION_2_3_32);
        wrapper.setExposeFields(true); // DTO для друку мають публічні final-поля
        cfg.setObjectWrapper(wrapper.build());
        this.freemarker = cfg;
    }

    /** Рендерить шаблон (наприклад "order-document.ftlx") з моделлю doc у PDF. */
    public byte[] render(String templateName, Object doc) {
        String xhtml = renderXhtml(templateName, doc);
        return toPdf(templateName, xhtml);
    }

    String renderXhtml(String templateName, Object doc) {
        Map<String, Object> root = new HashMap<>();
        root.put("doc", doc);
        root.put("fontFamily", fonts.family());
        try {
            Template template = freemarker.getTemplate(templateName);
            StringWriter out = new StringWriter();
            template.process(root, out);
            return out.toString();
        } catch (Exception e) {
            throw new ReportGenerationException("Помилка шаблону " + templateName, e);
        }
    }

    private byte[] toPdf(String templateName, String xhtml) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useFont(fonts::regularStream, fonts.family(), 400, BaseRendererBuilder.FontStyle.NORMAL, true);
            builder.useFont(fonts::boldStream, fonts.family(), 700, BaseRendererBuilder.FontStyle.NORMAL, true);
            builder.withHtmlContent(xhtml, null);
            builder.toStream(out);
            builder.run();
            byte[] pdf = out.toByteArray();
            if (pdf.length < 5 || !new String(pdf, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) {
                throw new ReportGenerationException("Рендер " + templateName + " не дав коректного PDF");
            }
            return pdf;
        } catch (ReportGenerationException e) {
            throw e;
        } catch (Exception e) {
            throw new ReportGenerationException("Помилка рендерингу PDF із шаблону " + templateName, e);
        }
    }
}
