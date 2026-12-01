package ru.perfdemo.view.report;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import io.jmix.core.metamodel.datatype.DatatypeFormatter;
import io.jmix.flowui.Dialogs;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.backgroundtask.BackgroundTask;
import io.jmix.flowui.backgroundtask.TaskLifeCycle;
import io.jmix.flowui.component.datepicker.TypedDatePicker;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import io.jmix.gridexportflowui.action.ExcelExportAction;
import io.jmix.gridexportflowui.exporter.ExportMode;
import org.springframework.beans.factory.annotation.Autowired;
import ru.perfdemo.entity.RepairCostReportRow;
import ru.perfdemo.service.RepairCostReportService;
import ru.perfdemo.view.main.MainView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Route(value = "repair-cost-report", layout = MainView.class)
@ViewController(id = "RepairCostReportView")
@ViewDescriptor(path = "repair-cost-report-view.xml")
public class RepairCostReportView extends StandardView {

    @ViewComponent
    private TypedDatePicker<LocalDate> fromField;
    @ViewComponent
    private TypedDatePicker<LocalDate> toField;
    @ViewComponent
    private Span summaryText;
    @ViewComponent
    private CollectionContainer<RepairCostReportRow> rowsDc;
    @ViewComponent("rowsDataGrid.excelExportAction")
    private ExcelExportAction excelExportAction;
    @ViewComponent
    private MessageBundle messageBundle;

    @Autowired
    private RepairCostReportService reportService;
    @Autowired
    private Dialogs dialogs;
    @Autowired
    private Notifications notifications;
    @Autowired
    private DatatypeFormatter datatypeFormatter;

    @Subscribe
    public void onInit(final InitEvent event) {
        LocalDate today = LocalDate.now();
        fromField.setTypedValue(today.withDayOfMonth(1).minusMonths(1));
        toField.setTypedValue(today);
        // Справка целиком лежит в контейнере, страниц нет: выгружаются все строки контейнера
        excelExportAction.setAvailableExportModes(List.of(ExportMode.CURRENT_PAGE));
    }

    @Subscribe(id = "buildButton", subject = "clickListener")
    public void onBuildButtonClick(final ClickEvent<JmixButton> event) {
        LocalDate from = fromField.getTypedValue();
        LocalDate to = toField.getTypedValue();
        if (from == null || to == null || from.isAfter(to)) {
            notifications.create(messageBundle.getMessage("invalidPeriod"))
                    .withType(Notifications.Type.WARNING)
                    .show();
            return;
        }
        // Правильное решение: справка строится фоновой задачей. Обработчик кнопки сразу
        // возвращает управление, и сессия пользователя не заблокирована на время запроса.
        dialogs.createBackgroundTaskDialog(new ReportTask(from, to))
                .withHeader(messageBundle.getMessage("reportTask.header"))
                .withText(messageBundle.getMessage("reportTask.text"))
                .withCancelAllowed(true)
                .open();
    }

    private void showRows(List<RepairCostReportRow> rows) {
        rowsDc.setItems(rows);
        long repairs = rows.stream().mapToLong(RepairCostReportRow::getRepairCount).sum();
        BigDecimal cost = rows.stream().map(RepairCostReportRow::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add);
        summaryText.setText(messageBundle.formatMessage("summaryText",
                datatypeFormatter.formatLong(repairs), datatypeFormatter.formatBigDecimal(cost)));
    }

    private class ReportTask extends BackgroundTask<Integer, List<RepairCostReportRow>> {

        private final LocalDate from;
        private final LocalDate to;

        ReportTask(LocalDate from, LocalDate to) {
            super(10, TimeUnit.MINUTES, RepairCostReportView.this);
            this.from = from;
            this.to = to;
        }

        @Override
        public List<RepairCostReportRow> run(TaskLifeCycle<Integer> taskLifeCycle) {
            return reportService.build(from, to);
        }

        @Override
        public void done(List<RepairCostReportRow> result) {
            showRows(result);
        }
    }
}
