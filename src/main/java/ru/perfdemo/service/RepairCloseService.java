package ru.perfdemo.service;

import io.jmix.core.DataManager;
import io.jmix.core.FetchPlan;
import io.jmix.core.FetchPlans;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairStatus;
import ru.perfdemo.registry.OwnerRegistryClient;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Закрытие ремонта: состояние «Закрыт», дата окончания, уведомление «Реестра собственников».
 */
@Service
public class RepairCloseService {

    private static final Logger log = LoggerFactory.getLogger(RepairCloseService.class);

    private final DataManager dataManager;
    private final FetchPlans fetchPlans;
    private final OwnerRegistryClient ownerRegistryClient;
    private final WagonSummaryService wagonSummaryService;

    public RepairCloseService(DataManager dataManager, FetchPlans fetchPlans,
                              OwnerRegistryClient ownerRegistryClient, WagonSummaryService wagonSummaryService) {
        this.dataManager = dataManager;
        this.fetchPlans = fetchPlans;
        this.ownerRegistryClient = ownerRegistryClient;
        this.wagonSummaryService = wagonSummaryService;
    }

    /**
     * @param registryNotified false, если ремонт закрыт, а реестр собственников не ответил
     */
    public record Result(String actNumber, boolean registryNotified) {
    }

    public static class RepairNotOpenException extends RuntimeException {
        public RepairNotOpenException(String actNumber) {
            super("Ремонт " + actNumber + " уже закрыт");
        }
    }

    public Result close(UUID repairId) {
        return close(dataManager.load(Repair.class).id(repairId).fetchPlan(closeFetchPlan()).one());
    }

    public Optional<Result> closeByActNumber(String actNumber) {
        return dataManager.load(Repair.class)
                .query("select r from Repair r where r.actNumber = :actNumber")
                .parameter("actNumber", actNumber)
                .fetchPlan(closeFetchPlan())
                .optional()
                .map(this::close);
    }

    private Result close(Repair repair) {
        if (repair.getStatus() != RepairStatus.OPEN) {
            throw new RepairNotOpenException(repair.getActNumber());
        }
        repair.setStatus(RepairStatus.CLOSED);
        if (repair.getEndDate() == null) {
            repair.setEndDate(LocalDate.now());
        }
        // DataManager сохраняет в своей транзакции и фиксирует её до возврата
        dataManager.saveWithoutReload(repair);
        wagonSummaryService.evict(repair.getWagon().getNumber());

        // Правильное решение: реестр вызывается после фиксации транзакции. Внутри транзакции
        // ожидание ответа держало бы соединение с базой: при зависшем реестре пул соединений
        // кончается, и встаёт всё приложение (ветка perf/05). Ошибка реестра не отменяет закрытие.
        try {
            ownerRegistryClient.repairClosed(new OwnerRegistryClient.RepairClosedNotice(
                    repair.getActNumber(),
                    repair.getWagon().getNumber(),
                    repair.getWagon().getOwner().getInn(),
                    repair.getEndDate(),
                    repair.getCost()));
            return new Result(repair.getActNumber(), true);
        } catch (RuntimeException e) {
            log.warn("Реестр собственников не принял уведомление о закрытии ремонта {}: {}",
                    repair.getActNumber(), e.toString());
            return new Result(repair.getActNumber(), false);
        }
    }

    private FetchPlan closeFetchPlan() {
        return fetchPlans.builder(Repair.class)
                .addFetchPlan(FetchPlan.BASE)
                .add("wagon", wagon -> wagon
                        .addFetchPlan(FetchPlan.INSTANCE_NAME)
                        .add("owner", FetchPlan.BASE))
                .build();
    }
}
