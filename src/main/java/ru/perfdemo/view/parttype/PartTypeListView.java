package ru.perfdemo.view.parttype;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.PartType;
import ru.perfdemo.view.main.MainView;

@Route(value = "part-types", layout = MainView.class)
@ViewController(id = "PartType.list")
@ViewDescriptor(path = "part-type-list-view.xml")
@LookupComponent("partTypesDataGrid")
@DialogMode(width = "64em")
public class PartTypeListView extends StandardListView<PartType> {
}
