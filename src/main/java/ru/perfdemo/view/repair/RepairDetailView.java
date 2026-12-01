package ru.perfdemo.view.repair;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.model.CollectionChangeType;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.model.InstanceContainer;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.Target;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairWork;
import ru.perfdemo.service.RepairCostCalculator;
import ru.perfdemo.view.main.MainView;

@Route(value = "repairs/:id", layout = MainView.class)
@ViewController(id = "Repair.detail")
@ViewDescriptor(path = "repair-detail-view.xml")
@EditedEntityContainer("repairDc")
public class RepairDetailView extends StandardDetailView<Repair> {

    @Autowired
    private RepairCostCalculator repairCostCalculator;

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

    private void recalculateCost() {
        getEditedEntity().setCost(repairCostCalculator.repairCost(getEditedEntity()));
    }
}
