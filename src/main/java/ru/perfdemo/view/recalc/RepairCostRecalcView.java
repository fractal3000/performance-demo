package ru.perfdemo.view.recalc;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.Dialogs;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.backgroundtask.BackgroundTask;
import io.jmix.flowui.backgroundtask.TaskLifeCycle;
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
import java.util.UUID;
import java.util.concurrent.TimeUnit;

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
    private Dialogs dialogs;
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
        long total = recalcService.countRepairs(depot.getId(), from, to);
        resultText.setText("");
        // Правильное решение: пересчёт идёт фоновой задачей, а не в обработчике кнопки. Обработчик
        // выполняется под блокировкой сессии Vaadin: пока он работает, не отвечает ни одна вкладка
        // этого пользователя (ветка perf/04).
        dialogs.createBackgroundTaskDialog(new RecalcTask(depot.getId(), from, to))
                .withHeader(messageBundle.getMessage("recalcTask.header"))
                .withText(messageBundle.formatMessage("recalcTask.text", total))
                .withTotal(total)
                .withShowProgressInPercentage(true)
                .withCancelAllowed(true)
                .open();
    }

    private class RecalcTask extends BackgroundTask<Integer, RepairCostRecalcService.Result> {

        private final UUID depotId;
        private final LocalDate from;
        private final LocalDate to;

        RecalcTask(UUID depotId, LocalDate from, LocalDate to) {
            super(30, TimeUnit.MINUTES, RepairCostRecalcView.this);
            this.depotId = depotId;
            this.from = from;
            this.to = to;
        }

        @Override
        public RepairCostRecalcService.Result run(TaskLifeCycle<Integer> taskLifeCycle) {
            return recalcService.recalculate(depotId, from, to,
                    processed -> publish(taskLifeCycle, processed),
                    taskLifeCycle::isCancelled);
        }

        private void publish(TaskLifeCycle<Integer> taskLifeCycle, int processed) {
            try {
                taskLifeCycle.publish(processed);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        @Override
        public void done(RepairCostRecalcService.Result result) {
            resultText.setText(messageBundle.formatMessage("resultText", result.processed(), result.changed()));
        }
    }
}
