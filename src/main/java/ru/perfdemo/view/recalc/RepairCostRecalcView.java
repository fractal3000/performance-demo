package ru.perfdemo.view.recalc;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.flowui.component.datepicker.TypedDatePicker;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import ru.perfdemo.entity.Depot;
import ru.perfdemo.service.RepairCostRecalcService;
import ru.perfdemo.view.main.MainView;

import java.time.LocalDate;

@Route(value = "repair-cost-recalc", layout = MainView.class)
@ViewController(id = "RepairCostRecalcView")
@ViewDescriptor(path = "repair-cost-recalc-view.xml")
public class RepairCostRecalcView extends StandardView {

    @ViewComponent
    private EntityComboBox<Depot> depotField;
    @ViewComponent
    private TypedDatePicker<LocalDate> fromField;
    @ViewComponent
    private TypedDatePicker<LocalDate> toField;
    @ViewComponent
    private Span resultText;
    @ViewComponent
    private MessageBundle messageBundle;

    @Autowired
    private RepairCostRecalcService recalcService;
    @Autowired
    private Notifications notifications;

    @Subscribe
    public void onInit(final InitEvent event) {
        LocalDate today = LocalDate.now();
        fromField.setTypedValue(today.withDayOfYear(1));
        toField.setTypedValue(today);
    }

    @Subscribe(id = "startButton", subject = "clickListener")
    public void onStartButtonClick(final ClickEvent<JmixButton> event) {
        Depot depot = depotField.getValue();
        LocalDate from = fromField.getTypedValue();
        LocalDate to = toField.getTypedValue();
        if (depot == null || from == null || to == null || from.isAfter(to)) {
            notifications.create(messageBundle.getMessage("invalidParameters"))
                    .withType(Notifications.Type.WARNING)
                    .show();
            return;
        }
        RepairCostRecalcService.Result result = recalcService.recalculate(depot.getId(), from, to,
                processed -> {
                }, () -> false);
        resultText.setText(messageBundle.formatMessage("resultText", result.processed(), result.changed()));
    }
}
