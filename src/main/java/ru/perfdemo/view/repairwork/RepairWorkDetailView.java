package ru.perfdemo.view.repairwork;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.model.InstanceContainer;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.Target;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import ru.perfdemo.entity.RepairWork;
import ru.perfdemo.entity.WorkType;
import ru.perfdemo.service.RepairCostCalculator;
import ru.perfdemo.view.main.MainView;

@Route(value = "repair-works/:id", layout = MainView.class)
@ViewController(id = "RepairWork.detail")
@ViewDescriptor(path = "repair-work-detail-view.xml")
@EditedEntityContainer("repairWorkDc")
public class RepairWorkDetailView extends StandardDetailView<RepairWork> {

    @Autowired
    private RepairCostCalculator repairCostCalculator;

    @Subscribe(id = "repairWorkDc", target = Target.DATA_CONTAINER)
    public void onRepairWorkDcItemPropertyChange(final InstanceContainer.ItemPropertyChangeEvent<RepairWork> event) {
        RepairWork work = event.getItem();
        if ("workType".equals(event.getProperty()) && event.getValue() instanceof WorkType workType) {
            work.setPrice(workType.getPrice());
        }
        if (!"amount".equals(event.getProperty())) {
            work.setAmount(repairCostCalculator.workAmount(work));
        }
    }
}
