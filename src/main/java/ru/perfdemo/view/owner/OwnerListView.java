package ru.perfdemo.view.owner;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.Owner;
import ru.perfdemo.view.main.MainView;

@Route(value = "owners", layout = MainView.class)
@ViewController(id = "Owner.list")
@ViewDescriptor(path = "owner-list-view.xml")
@LookupComponent("ownersDataGrid")
@DialogMode(width = "64em")
public class OwnerListView extends StandardListView<Owner> {
}
