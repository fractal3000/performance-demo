package ru.perfdemo.view.depot;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.Depot;
import ru.perfdemo.view.main.MainView;

@Route(value = "depots", layout = MainView.class)
@ViewController(id = "Depot.list")
@ViewDescriptor(path = "depot-list-view.xml")
@LookupComponent("depotsDataGrid")
@DialogMode(width = "64em")
public class DepotListView extends StandardListView<Depot> {
}
