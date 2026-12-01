package ru.perfdemo.repair;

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
import ru.perfdemo.entity.RepairWork;
import ru.perfdemo.test_support.AuthenticatedAsAdmin;
import ru.perfdemo.test_support.DepotTestData;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class RepairCostTest {

    @Autowired
    DataManager dataManager;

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
    void costIsSumOfWorkAmountsOnSave() {
        Repair repair = loadRepair();

        // 2 * 1000.00 + 3 * 150.50
        assertThat(repair.getCost()).isEqualByComparingTo("2451.50");
        assertThat(repair.getWorks())
                .extracting(RepairWork::getAmount)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactlyInAnyOrder(new BigDecimal("2000.00"), new BigDecimal("451.50"));
        assertThat(repair.getStatus()).isEqualTo(RepairStatus.OPEN);
    }

    @Test
    void costIsRecalculatedWhenWorkChangesTogetherWithRepair() {
        Repair repair = loadRepair();
        RepairWork work = repair.getWorks().stream()
                .filter(w -> w.getQuantity() == 3)
                .findFirst()
                .orElseThrow();
        work.setQuantity(1);

        dataManager.save(repair, work);

        assertThat(loadRepair().getCost()).isEqualByComparingTo("2150.50");
    }

    private Repair loadRepair() {
        return dataManager.load(Repair.class)
                .id(data.repair.getId())
                .fetchPlan(fp -> fp.addFetchPlan(FetchPlan.BASE)
                        .add("works", FetchPlan.BASE))
                .one();
    }
}
