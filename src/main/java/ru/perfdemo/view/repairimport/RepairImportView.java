package ru.perfdemo.view.repairimport;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.Dialogs;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.backgroundtask.BackgroundTask;
import io.jmix.flowui.backgroundtask.TaskLifeCycle;
import io.jmix.flowui.component.textarea.JmixTextArea;
import io.jmix.flowui.component.upload.FileUploadField;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;
import ru.perfdemo.service.importing.RepairCsvParser;
import ru.perfdemo.service.importing.RepairImportService;
import ru.perfdemo.view.main.MainView;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Route(value = "repair-import", layout = MainView.class)
@ViewController(id = "RepairImportView")
@ViewDescriptor(path = "repair-import-view.xml")
public class RepairImportView extends StandardView {

    @ViewComponent
    private FileUploadField fileField;
    @ViewComponent
    private Span resultText;
    @ViewComponent
    private JmixTextArea errorsField;
    @ViewComponent
    private MessageBundle messageBundle;

    @Autowired
    private RepairCsvParser parser;
    @Autowired
    private RepairImportService importService;
    @Autowired
    private Dialogs dialogs;
    @Autowired
    private Notifications notifications;

    @Subscribe(id = "importButton", subject = "clickListener")
    public void onImportButtonClick(final ClickEvent<JmixButton> event) {
        byte[] content = fileField.getValue();
        if (content == null) {
            notifications.create(messageBundle.getMessage("noFile"))
                    .withType(Notifications.Type.WARNING)
                    .show();
            return;
        }
        RepairCsvParser.ParseResult parsed = parser.parse(new ByteArrayInputStream(content));
        resultText.setText("");
        errorsField.setValue(String.join("\n", parsed.errors()));
        if (parsed.repairs().isEmpty()) {
            resultText.setText(messageBundle.getMessage("nothingToImport"));
            return;
        }
        dialogs.createBackgroundTaskDialog(new ImportTask(parsed))
                .withHeader(messageBundle.getMessage("importTask.header"))
                .withText(messageBundle.formatMessage("importTask.text", parsed.repairs().size()))
                .withTotal(parsed.repairs().size())
                .withShowProgressInPercentage(true)
                .withCancelAllowed(true)
                .open();
    }

    private class ImportTask extends BackgroundTask<Integer, RepairImportService.Result> {

        private final RepairCsvParser.ParseResult parsed;

        ImportTask(RepairCsvParser.ParseResult parsed) {
            super(30, TimeUnit.MINUTES, RepairImportView.this);
            this.parsed = parsed;
        }

        @Override
        public RepairImportService.Result run(TaskLifeCycle<Integer> taskLifeCycle) {
            return importService.importRepairs(parsed.repairs(), processed -> {
                try {
                    taskLifeCycle.publish(processed);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, taskLifeCycle::isCancelled);
        }

        @Override
        public void done(RepairImportService.Result result) {
            resultText.setText(messageBundle.formatMessage("resultText",
                    result.imported(), result.skippedExisting(), parsed.errors().size() + result.errors().size()));
            List<String> errors = new ArrayList<>(parsed.errors());
            errors.addAll(result.errors());
            errorsField.setValue(String.join("\n", errors));
        }
    }
}
