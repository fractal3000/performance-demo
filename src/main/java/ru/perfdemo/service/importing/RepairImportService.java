package ru.perfdemo.service.importing;

import io.jmix.core.DataManager;
import io.jmix.core.SaveContext;
import io.jmix.core.entity.KeyValueEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ru.perfdemo.entity.Depot;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairStatus;
import ru.perfdemo.entity.RepairWork;
import ru.perfdemo.entity.Wagon;
import ru.perfdemo.entity.WorkType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

/**
 * Сохраняет ремонты, прочитанные из файла загрузки. Акты, которые уже есть в базе, пропускаются.
 * Ремонт с датой окончания сохраняется закрытым, без неё — открытым.
 */
@Service
public class RepairImportService {

    private final DataManager dataManager;
    private final int batchSize;

    public RepairImportService(DataManager dataManager,
                               @Value("${depot.import.batch-size:100}") int batchSize) {
        this.dataManager = dataManager;
        this.batchSize = batchSize;
    }

    public record Result(int imported, int skippedExisting, List<String> errors, boolean cancelled) {
    }

    /**
     * @param onProgress получает число обработанных ремонтов после каждого пакета
     * @param cancelled  проверяется между пакетами; сохранённые пакеты остаются сохранёнными
     */
    public Result importRepairs(List<RepairCsvParser.RepairLine> repairs,
                                IntConsumer onProgress, BooleanSupplier cancelled) {
        // Справочники маленькие (30 депо, 200 видов работ): загружаются один раз в карты по коду
        Map<String, Depot> depots = dataManager.load(Depot.class).all().list().stream()
                .collect(Collectors.toMap(Depot::getCode, Function.identity()));
        Map<String, WorkType> workTypes = dataManager.load(WorkType.class).all().list().stream()
                .collect(Collectors.toMap(WorkType::getCode, Function.identity()));

        int imported = 0;
        int skipped = 0;
        int processed = 0;
        List<String> errors = new ArrayList<>();
        for (int start = 0; start < repairs.size(); start += batchSize) {
            if (cancelled.getAsBoolean()) {
                return new Result(imported, skipped, errors, true);
            }
            List<RepairCsvParser.RepairLine> batch =
                    repairs.subList(start, Math.min(start + batchSize, repairs.size()));
            Set<String> existing = existingActNumbers(batch);
            Map<String, UUID> wagonIds = wagonIdsByNumber(batch);

            // Правильное решение: пакет сохраняется одним SaveContext с setDiscardSaved(true).
            // Без него DataManager после сохранения заново загружает все сохранённые сущности,
            // чтобы вернуть их, а загрузке они не нужны: лишние запросы и память на каждый пакет.
            SaveContext saveContext = new SaveContext().setDiscardSaved(true);
            for (RepairCsvParser.RepairLine line : batch) {
                if (existing.contains(line.actNumber())) {
                    skipped++;
                    continue;
                }
                String error = addRepair(saveContext, line, depots, workTypes, wagonIds);
                if (error == null) {
                    imported++;
                } else {
                    errors.add("Строка " + line.lineNumber() + ", акт " + line.actNumber() + ": " + error);
                }
            }
            if (!saveContext.getEntitiesToSave().isEmpty()) {
                dataManager.save(saveContext);
            }
            processed += batch.size();
            onProgress.accept(processed);
        }
        return new Result(imported, skipped, errors, false);
    }

    private String addRepair(SaveContext saveContext, RepairCsvParser.RepairLine line, Map<String, Depot> depots,
                             Map<String, WorkType> workTypes, Map<String, UUID> wagonIds) {
        Depot depot = depots.get(line.depotCode());
        if (depot == null) {
            return "депо с кодом " + line.depotCode() + " не найдено";
        }
        UUID wagonId = wagonIds.get(line.wagonNumber());
        if (wagonId == null) {
            return "вагон " + line.wagonNumber() + " не найден";
        }
        for (RepairCsvParser.WorkLine work : line.works()) {
            if (!workTypes.containsKey(work.workCode())) {
                return "вид работы с кодом " + work.workCode() + " не найден";
            }
        }

        Repair repair = dataManager.create(Repair.class);
        repair.setActNumber(line.actNumber());
        repair.setWagon(dataManager.getReference(Wagon.class, wagonId));
        repair.setDepot(depot);
        repair.setKind(line.kind());
        repair.setStartDate(line.startDate());
        repair.setEndDate(line.endDate());
        repair.setStatus(line.endDate() == null ? RepairStatus.OPEN : RepairStatus.CLOSED);
        List<RepairWork> works = new ArrayList<>();
        for (RepairCsvParser.WorkLine workLine : line.works()) {
            WorkType workType = workTypes.get(workLine.workCode());
            RepairWork work = dataManager.create(RepairWork.class);
            work.setRepair(repair);
            work.setWorkType(workType);
            work.setQuantity(workLine.quantity());
            work.setPrice(workType.getPrice());
            works.add(work);
        }
        repair.setWorks(works);
        saveContext.saving(repair);
        works.forEach(saveContext::saving);
        return null;
    }

    private Set<String> existingActNumbers(List<RepairCsvParser.RepairLine> batch) {
        return dataManager.loadValues("select r.actNumber from Repair r where r.actNumber in :acts")
                .properties("actNumber")
                .parameter("acts", batch.stream().map(RepairCsvParser.RepairLine::actNumber).toList())
                .list().stream()
                .map(v -> v.<String>getValue("actNumber"))
                .collect(Collectors.toCollection(HashSet::new));
    }

    // Вагоны берутся проекцией «номер — идентификатор» и ссылкой по идентификатору: сущности
    // вагонов в хеш-карты не попадают, у них константный hashCode (см. Wagon)
    private Map<String, UUID> wagonIdsByNumber(List<RepairCsvParser.RepairLine> batch) {
        Map<String, UUID> result = new HashMap<>();
        for (KeyValueEntity row : dataManager.loadValues("select w.number, w.id from Wagon w where w.number in :numbers")
                .properties("number", "id")
                .parameter("numbers", batch.stream().map(RepairCsvParser.RepairLine::wagonNumber).distinct().toList())
                .list()) {
            result.put(row.getValue("number"), row.getValue("id"));
        }
        return result;
    }
}
