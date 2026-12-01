package ru.perfdemo.view.repair;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.view.main.MainView;

@Route(value = "repairs", layout = MainView.class)
@ViewController(id = "Repair.list")
@ViewDescriptor(path = "repair-list-view.xml")
@LookupComponent("repairsDataGrid")
@DialogMode(width = "80em")
public class RepairListView extends StandardListView<Repair> {
}
