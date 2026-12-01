package ru.perfdemo.repairimport;

import org.junit.jupiter.api.Test;
import ru.perfdemo.service.importing.RepairCsvParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class RepairCsvParserTest {

    private final RepairCsvParser parser = new RepairCsvParser();

    @Test
    void sampleFileParsesWithoutErrors() throws IOException {
        try (InputStream input = Files.newInputStream(Path.of("samples/repairs-sample.csv"))) {
            RepairCsvParser.ParseResult result = parser.parse(input);

            assertThat(result.errors()).isEmpty();
            assertThat(result.repairs()).hasSize(186);
            assertThat(result.repairs().stream().mapToInt(r -> r.works().size()).sum()).isEqualTo(1000);
        }
    }
}
