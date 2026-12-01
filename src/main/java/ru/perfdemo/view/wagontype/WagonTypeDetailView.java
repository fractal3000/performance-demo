package ru.perfdemo.view.wagontype;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.WagonType;
import ru.perfdemo.view.main.MainView;

@Route(value = "wagon-types/:id", layout = MainView.class)
@ViewController(id = "WagonType.detail")
@ViewDescriptor(path = "wagon-type-detail-view.xml")
@EditedEntityContainer("wagonTypeDc")
public class WagonTypeDetailView extends StandardDetailView<WagonType> {
}
