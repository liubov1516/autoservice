package com.example.autoservice.batch;

import org.junit.jupiter.api.Test;
import org.springframework.batch.item.file.transform.IncorrectTokenCountException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PartCsvLineMapperTest {

    private final PartCsvLineMapper mapper = new PartCsvLineMapper();

    @Test
    void mapsFieldsAndRemembersLineNumber() {
        PartCsvRow row = mapper.mapLine("OIL-1,Моторна олива,25.50,40", 7);

        assertThat(row).isEqualTo(new PartCsvRow(7, "OIL-1", "Моторна олива", "25.50", "40"));
    }

    @Test
    void quotedFieldMayContainComma() {
        PartCsvRow row = mapper.mapLine("SPK-4,\"Свічка, іридієва\",12.30,60", 3);

        assertThat(row.name()).isEqualTo("Свічка, іридієва");
        assertThat(row.price()).isEqualTo("12.30");
    }

    @Test
    void wrongNumberOfFieldsIsRejected() {
        assertThatThrownBy(() -> mapper.mapLine("SHORT,two fields", 6))
                .isInstanceOf(IncorrectTokenCountException.class);
        assertThatThrownBy(() -> mapper.mapLine("A,B,1,2,3", 6))
                .isInstanceOf(IncorrectTokenCountException.class);
    }
}
