package ru.perfdemo.view.wagontype;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.WagonType;
import ru.perfdemo.view.main.MainView;

@Route(value = "wagon-types", layout = MainView.class)
@ViewController(id = "WagonType.list")
@ViewDescriptor(path = "wagon-type-list-view.xml")
@LookupComponent("wagonTypesDataGrid")
@DialogMode(width = "64em")
public class WagonTypeListView extends StandardListView<WagonType> {
}
