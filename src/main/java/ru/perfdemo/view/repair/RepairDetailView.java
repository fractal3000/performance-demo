package ru.perfdemo.view.repair;

import com.vaadin.flow.router.Route;
import io.jmix.core.EntityStates;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.kit.action.ActionPerformedEvent;
import io.jmix.flowui.kit.action.Action;
import io.jmix.flowui.model.CollectionChangeType;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.model.InstanceContainer;
import io.jmix.flowui.model.InstanceLoader;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.Target;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairStatus;
import ru.perfdemo.entity.RepairWork;
import ru.perfdemo.service.RepairCloseService;
import ru.perfdemo.service.RepairCostCalculator;
import ru.perfdemo.view.main.MainView;

@Route(value = "repairs/:id", layout = MainView.class)
@ViewController(id = "Repair.detail")
@ViewDescriptor(path = "repair-detail-view.xml")
@EditedEntityContainer("repairDc")
public class RepairDetailView extends StandardDetailView<Repair> {

    @Autowired
    private RepairCostCalculator repairCostCalculator;
    @Autowired
    private RepairCloseService repairCloseService;
    @Autowired
    private EntityStates entityStates;
    @Autowired
    private Notifications notifications;

    @ViewComponent
    private Action closeRepairAction;
    @ViewComponent
    private InstanceLoader<Repair> repairDl;
    @ViewComponent
    private MessageBundle messageBundle;

    @Subscribe(id = "repairDc", target = Target.DATA_CONTAINER)
    public void onRepairDcItemChange(final InstanceContainer.ItemChangeEvent<Repair> event) {
        Repair repair = event.getItem();
        closeRepairAction.setEnabled(repair != null
                && !entityStates.isNew(repair)
                && repair.getStatus() == RepairStatus.OPEN);
    }

    @Subscribe(id = "worksDc", target = Target.DATA_CONTAINER)
    public void onWorksDcCollectionChange(final CollectionContainer.CollectionChangeEvent<RepairWork> event) {
        if (event.getChangeType() != CollectionChangeType.REFRESH) {
            recalculateCost();
        }
    }

    @Subscribe(id = "worksDc", target = Target.DATA_CONTAINER)
    public void onWorksDcItemPropertyChange(final InstanceContainer.ItemPropertyChangeEvent<RepairWork> event) {
        recalculateCost();
    }

    @Subscribe("closeRepairAction")
    public void onCloseRepairAction(final ActionPerformedEvent event) {
        if (hasUnsavedChanges()) {
            notifications.create(messageBundle.getMessage("saveBeforeClosing"))
                    .withType(Notifications.Type.WARNING)
                    .show();
            return;
        }
        try {
            RepairCloseService.Result result = repairCloseService.close(getEditedEntity().getId());
            String message = messageBundle.formatMessage(
                    result.registryNotified() ? "repairClosed" : "registryNotNotified", result.actNumber());
            notifications.create(message)
                    .withType(result.registryNotified() ? Notifications.Type.SUCCESS : Notifications.Type.WARNING)
                    .show();
        } catch (RepairCloseService.RepairNotOpenException e) {
            notifications.create(e.getMessage())
                    .withType(Notifications.Type.WARNING)
                    .show();
        }
        repairDl.load();
    }

    private void recalculateCost() {
        getEditedEntity().setCost(repairCostCalculator.repairCost(getEditedEntity()));
    }
}
