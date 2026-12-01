package ru.perfdemo.view.worktype;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.WorkType;
import ru.perfdemo.view.main.MainView;

@Route(value = "work-types/:id", layout = MainView.class)
@ViewController(id = "WorkType.detail")
@ViewDescriptor(path = "work-type-detail-view.xml")
@EditedEntityContainer("workTypeDc")
public class WorkTypeDetailView extends StandardDetailView<WorkType> {
}
