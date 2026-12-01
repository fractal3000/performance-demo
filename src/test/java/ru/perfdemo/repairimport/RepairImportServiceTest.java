package ru.perfdemo.repairimport;

import io.jmix.core.DataManager;
import io.jmix.core.FetchPlan;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairStatus;
import ru.perfdemo.service.importing.RepairCsvParser;
import ru.perfdemo.service.importing.RepairImportService;
import ru.perfdemo.test_support.AuthenticatedAsAdmin;
import ru.perfdemo.test_support.DepotTestData;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class RepairImportServiceTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    RepairCsvParser parser;
    @Autowired
    RepairImportService importService;

    DepotTestData data;
    String closedAct;
    String openAct;

    @BeforeEach
    void setUp() {
        data = new DepotTestData(dataManager).create();
        closedAct = "IT" + data.repair.getActNumber();
        openAct = "IO" + data.repair.getActNumber();
    }

    @AfterEach
    void tearDown() {
        dataManager.load(Repair.class)
                .query("select r from Repair r where r.actNumber in :acts")
                .parameter("acts", List.of(closedAct, openAct))
                .list()
                .forEach(dataManager::remove);
        data.cleanup();
    }

    @Test
    void importsRepairsWithWorksAndReportsUnknownReferences() {
        String csv = """
                act_number;wagon_number;depot_code;kind;start_date;end_date;work_code;quantity
                %1$s;%3$s;%4$s;DEPOT;2026-11-02;2026-11-10;%5$s;2
                %1$s;%3$s;%4$s;DEPOT;2026-11-02;2026-11-10;%5$s;1
                %2$s;%3$s;%4$s;CURRENT;2026-11-05;;%5$s;1
                BAD-1;00000000;%4$s;CURRENT;2026-11-05;;%5$s;1
                BAD-2;%3$s;%4$s;UNKNOWN;2026-11-05;;%5$s;1
                """.formatted(closedAct, openAct, data.wagon.getNumber(), data.depot.getCode(),
                data.workType.getCode());

        RepairCsvParser.ParseResult parsed = parser.parse(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
        RepairImportService.Result result = importService.importRepairs(parsed.repairs(), p -> {
        }, () -> false);

        assertThat(parsed.errors()).singleElement().asString().startsWith("Строка 6");
        assertThat(result.imported()).isEqualTo(2);
        assertThat(result.errors()).singleElement().asString().contains("BAD-1").contains("00000000");

        Repair closed = loadByAct(closedAct);
        // цена вида работы 1000.00, количество 2 + 1
        assertThat(closed.getCost()).isEqualByComparingTo("3000.00");
        assertThat(closed.getStatus()).isEqualTo(RepairStatus.CLOSED);
        assertThat(closed.getWorks()).hasSize(2);
        assertThat(loadByAct(openAct).getStatus()).isEqualTo(RepairStatus.OPEN);

        RepairImportService.Result again = importService.importRepairs(parsed.repairs(), p -> {
        }, () -> false);
        assertThat(again.imported()).isZero();
        assertThat(again.skippedExisting()).isEqualTo(2);
    }

    private Repair loadByAct(String actNumber) {
        return dataManager.load(Repair.class)
                .query("select r from Repair r where r.actNumber = :act")
                .parameter("act", actNumber)
                .fetchPlan(fp -> fp.addFetchPlan(FetchPlan.BASE).add("works", FetchPlan.BASE))
                .one();
    }
}
