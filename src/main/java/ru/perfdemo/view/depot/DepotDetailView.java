package ru.perfdemo.view.depot;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.Depot;
import ru.perfdemo.view.main.MainView;

@Route(value = "depots/:id", layout = MainView.class)
@ViewController(id = "Depot.detail")
@ViewDescriptor(path = "depot-detail-view.xml")
@EditedEntityContainer("depotDc")
public class DepotDetailView extends StandardDetailView<Depot> {
}
