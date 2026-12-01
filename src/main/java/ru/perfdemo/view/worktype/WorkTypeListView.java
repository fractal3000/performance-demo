package ru.perfdemo.view.worktype;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.WorkType;
import ru.perfdemo.view.main.MainView;

@Route(value = "work-types", layout = MainView.class)
@ViewController(id = "WorkType.list")
@ViewDescriptor(path = "work-type-list-view.xml")
@LookupComponent("workTypesDataGrid")
@DialogMode(width = "64em")
public class WorkTypeListView extends StandardListView<WorkType> {
}
