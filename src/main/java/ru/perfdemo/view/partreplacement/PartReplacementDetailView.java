package ru.perfdemo.view.partreplacement;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import ru.perfdemo.entity.PartReplacement;
import ru.perfdemo.view.main.MainView;

@Route(value = "part-replacements/:id", layout = MainView.class)
@ViewController(id = "PartReplacement.detail")
@ViewDescriptor(path = "part-replacement-detail-view.xml")
@EditedEntityContainer("partReplacementDc")
public class PartReplacementDetailView extends StandardDetailView<PartReplacement> {
}
