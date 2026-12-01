package ru.perfdemo.recalc;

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
import ru.perfdemo.service.RepairCostRecalcService;
import ru.perfdemo.test_support.AuthenticatedAsAdmin;
import ru.perfdemo.test_support.DepotTestData;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class RepairCostRecalcServiceTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    RepairCostRecalcService recalcService;

    DepotTestData data;
    LocalDate from;
    LocalDate to;

    @BeforeEach
    void setUp() {
        data = new DepotTestData(dataManager).create();
        from = data.repair.getStartDate().minusDays(1);
        to = data.repair.getStartDate().plusDays(1);
        // Без работ в плане загрузки слушатель сохранения не пересчитывает стоимость: искажаем её напрямую
        Repair repair = loadRepair();
        repair.setCost(BigDecimal.ONE);
        dataManager.saveWithoutReload(repair);
    }

    @AfterEach
    void tearDown() {
        data.cleanup();
    }

    @Test
    void recalculatesCostFromWorks() {
        List<Integer> progress = new ArrayList<>();

        RepairCostRecalcService.Result result = recalcService.recalculate(
                data.depot.getId(), from, to, progress::add, () -> false);

        assertThat(result).isEqualTo(new RepairCostRecalcService.Result(1, 1, false));
        assertThat(progress).containsExactly(1);
        // 2 * 1000.00 + 3 * 150.50
        assertThat(loadRepair().getCost()).isEqualByComparingTo("2451.50");
        assertThat(recalcService.countRepairs(data.depot.getId(), from, to)).isEqualTo(1);
    }

    @Test
    void cancelledRecalculationSavesNothing() {
        RepairCostRecalcService.Result result = recalcService.recalculate(
                data.depot.getId(), from, to, processed -> {
                }, () -> true);

        assertThat(result.cancelled()).isTrue();
        assertThat(result.processed()).isZero();
        assertThat(loadRepair().getCost()).isEqualByComparingTo("1");
    }

    private Repair loadRepair() {
        return dataManager.load(Repair.class).id(data.repair.getId()).fetchPlan(FetchPlan.BASE).one();
    }
}
