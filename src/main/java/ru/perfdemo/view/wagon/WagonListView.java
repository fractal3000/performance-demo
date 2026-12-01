package ru.perfdemo.view.wagon;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.Wagon;
import ru.perfdemo.view.main.MainView;

@Route(value = "wagons", layout = MainView.class)
@ViewController(id = "Wagon.list")
@ViewDescriptor(path = "wagon-list-view.xml")
@LookupComponent("wagonsDataGrid")
@DialogMode(width = "64em")
public class WagonListView extends StandardListView<Wagon> {
}
