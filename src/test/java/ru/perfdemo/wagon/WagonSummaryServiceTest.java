package ru.perfdemo.wagon;

import io.jmix.core.DataManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairKind;
import ru.perfdemo.service.WagonSummary;
import ru.perfdemo.service.WagonSummaryService;
import ru.perfdemo.test_support.AuthenticatedAsAdmin;
import ru.perfdemo.test_support.DepotTestData;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class WagonSummaryServiceTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    WagonSummaryService wagonSummaryService;

    DepotTestData data;

    @BeforeEach
    void setUp() {
        data = new DepotTestData(dataManager).create();
    }

    @AfterEach
    void tearDown() {
        wagonSummaryService.evict(data.wagon.getNumber());
        data.cleanup();
    }

    @Test
    void summaryAggregatesRepairsOfTheWagon() {
        WagonSummary summary = wagonSummaryService.getSummary(data.wagon.getNumber());

        assertThat(summary.repairCount()).isEqualTo(1);
        assertThat(summary.totalCost()).isEqualByComparingTo("2451.50");
        assertThat(summary.lastRepairDate()).isEqualTo(data.repair.getStartDate());
        assertThat(summary.byKind()).singleElement().satisfies(kind -> {
            assertThat(kind.kind()).isEqualTo(RepairKind.DEPOT);
            assertThat(kind.repairCount()).isEqualTo(1);
            assertThat(kind.totalCost()).isEqualByComparingTo("2451.50");
        });
        assertThat(summary.repairs()).singleElement().satisfies(repair -> {
            assertThat(repair.actNumber()).isEqualTo(data.repair.getActNumber());
            assertThat(repair.works()).hasSize(2);
        });
    }

    @Test
    void wagonWithoutRepairsHasEmptySummary() {
        dataManager.remove(dataManager.load(Repair.class).id(data.repair.getId()).one());

        WagonSummary summary = wagonSummaryService.getSummary(data.wagon.getNumber());

        assertThat(summary.repairCount()).isZero();
        assertThat(summary.byKind()).isEmpty();
        assertThat(summary.lastRepairDate()).isNull();
    }

    @Test
    void unknownWagonHasNoSummaryAndIsNotCached() {
        assertThat(wagonSummaryService.getSummary("00000000")).isNull();
    }

    @Test
    void summaryIsServedFromCacheUntilEvicted() {
        WagonSummary first = wagonSummaryService.getSummary(data.wagon.getNumber());

        assertThat(wagonSummaryService.getSummary(data.wagon.getNumber())).isSameAs(first);

        wagonSummaryService.evict(data.wagon.getNumber());
        assertThat(wagonSummaryService.getSummary(data.wagon.getNumber())).isNotSameAs(first);
    }
}
