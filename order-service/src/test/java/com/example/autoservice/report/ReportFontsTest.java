package com.example.autoservice.report;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReportFontsTest {

    @Test
    void bundledFontsPassStartupCheck() {
        assertThat(new ReportFonts(ReportTestSupport.props()).family()).isEqualTo("DejaVu Sans");
    }

    @Test
    void missingFontStopsStartup() {
        ReportProperties p = new ReportProperties(ZoneId.of("Europe/Kyiv"), 2, 500,
                new ReportProperties.Fonts("X", "fonts/missing.ttf", "fonts/DejaVuSans-Bold.ttf"),
                new ReportProperties.Discount(BigDecimal.ZERO, BigDecimal.ZERO), BigDecimal.ZERO);

        assertThatThrownBy(() -> new ReportFonts(p))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("fonts/missing.ttf");
    }

    @Test
    void fileThatIsNotAFontStopsStartup() {
        ReportProperties p = new ReportProperties(ZoneId.of("Europe/Kyiv"), 2, 500,
                new ReportProperties.Fonts("X", "application.yml", "fonts/DejaVuSans-Bold.ttf"),
                new ReportProperties.Discount(BigDecimal.ZERO, BigDecimal.ZERO), BigDecimal.ZERO);

        assertThatThrownBy(() -> new ReportFonts(p)).isInstanceOf(IllegalStateException.class);
    }
}
