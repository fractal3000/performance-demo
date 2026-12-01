package ru.perfdemo.report;

import io.jmix.core.DataManager;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.perfdemo.entity.RepairCostReportRow;
import ru.perfdemo.service.RepairCostReportService;
import ru.perfdemo.test_support.AuthenticatedAsAdmin;
import ru.perfdemo.test_support.DepotTestData;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class RepairCostReportServiceTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    RepairCostReportService reportService;
    @Autowired
    MeterRegistry meterRegistry;

    DepotTestData data;

    @BeforeEach
    void setUp() {
        data = new DepotTestData(dataManager).create();
    }

    @AfterEach
    void tearDown() {
        data.cleanup();
    }

    @Test
    void reportGroupsRepairsOfThePeriodByDepotAndOwner() {
        LocalDate start = data.repair.getStartDate();
        long builtBefore = reportTimerCount();

        List<RepairCostReportRow> rows = reportService.build(start, start);

        // Построение справки наблюдается: таймер с меткой длины периода
        assertThat(reportTimerCount()).isEqualTo(builtBefore + 1);

        assertThat(rows)
                .filteredOn(row -> row.getDepotName().equals(data.depot.getName()))
                .singleElement()
                .satisfies(row -> {
                    assertThat(row.getOwnerName()).isEqualTo(data.owner.getName());
                    assertThat(row.getRepairCount()).isEqualTo(1);
                    assertThat(row.getWagonCount()).isEqualTo(1);
                    assertThat(row.getTotalCost()).isEqualByComparingTo("2451.50");
                });
    }

    private long reportTimerCount() {
        Timer timer = meterRegistry.find("depot.report.build").tag("report.period", "month").timer();
        return timer == null ? 0 : timer.count();
    }

    @Test
    void repairsOutsideThePeriodAreNotCounted() {
        LocalDate start = data.repair.getStartDate();

        List<RepairCostReportRow> rows = reportService.build(start.plusDays(1), start.plusDays(30));

        assertThat(rows).noneMatch(row -> row.getDepotName().equals(data.depot.getName()));
    }
}
