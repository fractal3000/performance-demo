package ru.perfdemo.close;

import io.jmix.core.DataManager;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairStatus;
import ru.perfdemo.registry.OwnerRegistryClient;
import ru.perfdemo.service.RepairCloseService;
import ru.perfdemo.test_support.AuthenticatedAsAdmin;
import ru.perfdemo.test_support.DepotTestData;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class RepairCloseServiceTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    RepairCloseService repairCloseService;
    @MockitoBean
    OwnerRegistryClient ownerRegistryClient;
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
    void closingSetsStatusAndEndDateAndNotifiesRegistry() {
        RepairCloseService.Result result = repairCloseService.closeByActNumber(data.repair.getActNumber()).orElseThrow();

        assertThat(result.registryNotified()).isTrue();
        Repair repair = dataManager.load(Repair.class).id(data.repair.getId()).one();
        assertThat(repair.getStatus()).isEqualTo(RepairStatus.CLOSED);
        assertThat(repair.getEndDate()).isEqualTo(LocalDate.now());

        ArgumentCaptor<OwnerRegistryClient.RepairClosedNotice> notice =
                ArgumentCaptor.forClass(OwnerRegistryClient.RepairClosedNotice.class);
        verify(ownerRegistryClient).repairClosed(notice.capture());
        assertThat(notice.getValue().actNumber()).isEqualTo(data.repair.getActNumber());
        assertThat(notice.getValue().wagonNumber()).isEqualTo(data.wagon.getNumber());
        assertThat(notice.getValue().ownerInn()).isEqualTo(data.owner.getInn());
        assertThat(notice.getValue().cost()).isEqualByComparingTo("2451.50");
    }

    @Test
    void registryFailureDoesNotUndoClosing() {
        doThrow(new ResourceAccessException("Read timed out")).when(ownerRegistryClient).repairClosed(any());

        long failedBefore = closeTimerCount("closed-registry-failed");

        RepairCloseService.Result result = repairCloseService.close(data.repair.getId());

        assertThat(result.registryNotified()).isFalse();
        // Закрытие наблюдается: таймер с меткой исхода
        assertThat(closeTimerCount("closed-registry-failed")).isEqualTo(failedBefore + 1);
        assertThat(dataManager.load(Repair.class).id(data.repair.getId()).one().getStatus())
                .isEqualTo(RepairStatus.CLOSED);
    }

    private long closeTimerCount(String outcome) {
        Timer timer = meterRegistry.find("depot.repair.close").tag("outcome", outcome).timer();
        return timer == null ? 0 : timer.count();
    }

    @Test
    void closedRepairCannotBeClosedAgain() {
        repairCloseService.close(data.repair.getId());

        assertThatThrownBy(() -> repairCloseService.close(data.repair.getId()))
                .isInstanceOf(RepairCloseService.RepairNotOpenException.class);
    }

    @Test
    void unknownActNumberGivesEmptyResult() {
        assertThat(repairCloseService.closeByActNumber("NO-SUCH-ACT")).isEmpty();
    }
}
