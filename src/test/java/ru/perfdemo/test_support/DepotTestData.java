package ru.perfdemo.test_support;

import io.jmix.core.DataManager;
import io.jmix.core.Id;
import io.jmix.core.SaveContext;
import ru.perfdemo.entity.Depot;
import ru.perfdemo.entity.Owner;
import ru.perfdemo.entity.Part;
import ru.perfdemo.entity.PartReplacement;
import ru.perfdemo.entity.PartType;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairKind;
import ru.perfdemo.entity.RepairWork;
import ru.perfdemo.entity.Wagon;
import ru.perfdemo.entity.WagonType;
import ru.perfdemo.entity.WorkType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Набор связанных записей для тестов: справочники, вагон с двумя деталями и ремонт
 * с двумя работами и одной заменой детали. Удаляет за собой всё, что создал.
 */
public class DepotTestData {

    private final DataManager dataManager;
    private final List<Object> created = new ArrayList<>();

    public Depot depot;
    public Owner owner;
    public WagonType wagonType;
    public PartType partType;
    public WorkType workType;
    public Wagon wagon;
    public Part removedPart;
    public Part installedPart;
    public Repair repair;

    public DepotTestData(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    public DepotTestData create() {
        String suffix = String.valueOf(ThreadLocalRandom.current().nextInt(100_000, 1_000_000));

        depot = dataManager.create(Depot.class);
        depot.setCode("D" + suffix);
        depot.setName("Депо " + suffix);
        depot.setRailway("Тестовая");

        owner = dataManager.create(Owner.class);
        owner.setName("Собственник " + suffix);
        owner.setInn("7700" + suffix);

        wagonType = dataManager.create(WagonType.class);
        wagonType.setCode("W" + suffix);
        wagonType.setName("Полувагон " + suffix);

        partType = dataManager.create(PartType.class);
        partType.setCode("P" + suffix);
        partType.setName("Колёсная пара " + suffix);

        workType = dataManager.create(WorkType.class);
        workType.setCode("R" + suffix);
        workType.setName("Обточка " + suffix);
        workType.setNormHours(new BigDecimal("2.50"));
        workType.setPrice(new BigDecimal("1000.00"));

        wagon = dataManager.create(Wagon.class);
        wagon.setId(UUID.randomUUID());
        wagon.setNumber("6" + suffix + "0");
        wagon.setType(wagonType);
        wagon.setOwner(owner);
        wagon.setBuildYear(2010);

        removedPart = part("RP" + suffix, wagon);
        installedPart = part("IP" + suffix, null);

        repair = dataManager.create(Repair.class);
        repair.setActNumber("A" + suffix);
        repair.setWagon(wagon);
        repair.setDepot(depot);
        repair.setKind(RepairKind.DEPOT);
        repair.setStartDate(LocalDate.now().minusDays(10));

        RepairWork first = work(2, new BigDecimal("1000.00"));
        RepairWork second = work(3, new BigDecimal("150.50"));
        repair.setWorks(new ArrayList<>(List.of(first, second)));

        PartReplacement replacement = dataManager.create(PartReplacement.class);
        replacement.setRepair(repair);
        replacement.setRemovedPart(removedPart);
        replacement.setInstalledPart(installedPart);
        replacement.setReason("Износ");
        repair.setPartReplacements(new ArrayList<>(List.of(replacement)));

        dataManager.save(new SaveContext().saving(depot, owner, wagonType, partType, workType, wagon,
                removedPart, installedPart, repair, first, second, replacement));

        created.addAll(List.of(repair, installedPart, removedPart, wagon, workType, partType, wagonType, owner, depot));
        return this;
    }

    private Part part(String factoryNumber, Wagon installedOn) {
        Part part = dataManager.create(Part.class);
        part.setPartType(partType);
        part.setFactoryNumber(factoryNumber);
        part.setManufactureYear(2015);
        part.setWagon(installedOn);
        return part;
    }

    private RepairWork work(int quantity, BigDecimal price) {
        RepairWork work = dataManager.create(RepairWork.class);
        work.setRepair(repair);
        work.setWorkType(workType);
        work.setQuantity(quantity);
        work.setPrice(price);
        return work;
    }

    /**
     * Работы и замены деталей удаляет внешний ключ с каскадным удалением вместе с ремонтом.
     */
    public void cleanup() {
        created.forEach(entity -> dataManager.load(Id.of(entity)).optional().ifPresent(dataManager::remove));
        created.clear();
    }
}
