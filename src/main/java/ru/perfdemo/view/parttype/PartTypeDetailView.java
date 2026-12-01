package ru.perfdemo.view.parttype;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.PartType;
import ru.perfdemo.view.main.MainView;

@Route(value = "part-types/:id", layout = MainView.class)
@ViewController(id = "PartType.detail")
@ViewDescriptor(path = "part-type-detail-view.xml")
@EditedEntityContainer("partTypeDc")
public class PartTypeDetailView extends StandardDetailView<PartType> {
}
