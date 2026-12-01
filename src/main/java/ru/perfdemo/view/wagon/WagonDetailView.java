package ru.perfdemo.view.wagon;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.Wagon;
import ru.perfdemo.view.main.MainView;

@Route(value = "wagons/:id", layout = MainView.class)
@ViewController(id = "Wagon.detail")
@ViewDescriptor(path = "wagon-detail-view.xml")
@EditedEntityContainer("wagonDc")
public class WagonDetailView extends StandardDetailView<Wagon> {
}
