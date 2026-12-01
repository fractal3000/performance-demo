package ru.perfdemo.security;

import io.jmix.security.model.EntityAttributePolicyAction;
import io.jmix.security.model.EntityPolicyAction;
import io.jmix.security.role.annotation.EntityAttributePolicy;
import io.jmix.security.role.annotation.EntityPolicy;
import io.jmix.security.role.annotation.ResourceRole;
import io.jmix.securityflowui.role.annotation.MenuPolicy;
import io.jmix.securityflowui.role.annotation.ViewPolicy;
import ru.perfdemo.entity.Depot;
import ru.perfdemo.entity.Owner;
import ru.perfdemo.entity.Part;
import ru.perfdemo.entity.PartReplacement;
import ru.perfdemo.entity.PartType;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairCostReportRow;
import ru.perfdemo.entity.RepairWork;
import ru.perfdemo.entity.Wagon;
import ru.perfdemo.entity.WagonType;
import ru.perfdemo.entity.WorkType;

/**
 * Мастер депо: ведёт ремонты, справочники и вагоны только просматривает.
 */
@ResourceRole(name = "Мастер депо", code = DepotMasterRole.CODE)
public interface DepotMasterRole {

    String CODE = "depot-master";

    @EntityAttributePolicy(entityClass = Repair.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityPolicy(entityClass = Repair.class, actions = EntityPolicyAction.ALL)
    void repair();

    @EntityAttributePolicy(entityClass = RepairWork.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityPolicy(entityClass = RepairWork.class, actions = EntityPolicyAction.ALL)
    void repairWork();

    @EntityAttributePolicy(entityClass = PartReplacement.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    @EntityPolicy(entityClass = PartReplacement.class, actions = EntityPolicyAction.ALL)
    void partReplacement();

    @EntityAttributePolicy(entityClass = Wagon.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityPolicy(entityClass = Wagon.class, actions = EntityPolicyAction.READ)
    void wagon();

    @EntityAttributePolicy(entityClass = Part.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityPolicy(entityClass = Part.class, actions = EntityPolicyAction.READ)
    void part();

    @EntityAttributePolicy(entityClass = Depot.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityPolicy(entityClass = Depot.class, actions = EntityPolicyAction.READ)
    void depot();

    @EntityAttributePolicy(entityClass = Owner.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityPolicy(entityClass = Owner.class, actions = EntityPolicyAction.READ)
    void owner();

    @EntityAttributePolicy(entityClass = WagonType.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityPolicy(entityClass = WagonType.class, actions = EntityPolicyAction.READ)
    void wagonType();

    @EntityAttributePolicy(entityClass = PartType.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityPolicy(entityClass = PartType.class, actions = EntityPolicyAction.READ)
    void partType();

    @EntityAttributePolicy(entityClass = WorkType.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityPolicy(entityClass = WorkType.class, actions = EntityPolicyAction.READ)
    void workType();

    @EntityAttributePolicy(entityClass = RepairCostReportRow.class, attributes = "*", action = EntityAttributePolicyAction.VIEW)
    @EntityPolicy(entityClass = RepairCostReportRow.class, actions = EntityPolicyAction.READ)
    void repairCostReportRow();

    @ViewPolicy(viewIds = {
            "RepairCostReportView",
            "RepairCostRecalcView",
            "RepairImportView",
            "Repair.list",
            "Repair.detail",
            "RepairWork.detail",
            "PartReplacement.detail",
            "Wagon.list",
            "Wagon.detail",
            "Depot.list",
            "Depot.detail",
            "Owner.list",
            "Owner.detail",
            "WagonType.list",
            "WagonType.detail",
            "PartType.list",
            "PartType.detail",
            "WorkType.list",
            "WorkType.detail"
    })
    @MenuPolicy(menuIds = {
            "RepairCostReportView",
            "RepairCostRecalcView",
            "RepairImportView",
            "Repair.list",
            "Wagon.list",
            "Depot.list",
            "Owner.list",
            "WagonType.list",
            "PartType.list",
            "WorkType.list"
    })
    void views();
}
