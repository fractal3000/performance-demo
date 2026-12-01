package ru.perfdemo.view.wagon;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;
import io.jmix.core.Messages;
import io.jmix.core.metamodel.datatype.DatatypeFormatter;
import io.jmix.flowui.model.InstanceContainer;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.Target;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import ru.perfdemo.entity.Wagon;
import ru.perfdemo.service.WagonSummary;
import ru.perfdemo.service.WagonSummaryService;
import ru.perfdemo.view.main.MainView;

import java.util.stream.Collectors;

@Route(value = "wagons/:id", layout = MainView.class)
@ViewController(id = "Wagon.detail")
@ViewDescriptor(path = "wagon-detail-view.xml")
@EditedEntityContainer("wagonDc")
public class WagonDetailView extends StandardDetailView<Wagon> {

    @ViewComponent
    private Span summaryTotalText;
    @ViewComponent
    private Span summaryByKindText;
    @ViewComponent
    private MessageBundle messageBundle;

    @Autowired
    private WagonSummaryService wagonSummaryService;
    @Autowired
    private DatatypeFormatter datatypeFormatter;
    @Autowired
    private Messages messages;

    @Subscribe(id = "wagonDc", target = Target.DATA_CONTAINER)
    public void onWagonDcItemChange(final InstanceContainer.ItemChangeEvent<Wagon> event) {
        Wagon wagon = event.getItem();
        if (wagon == null || wagon.getNumber() == null) {
            summaryTotalText.setText(messageBundle.getMessage("summaryEmpty"));
            summaryByKindText.setText("");
            return;
        }
        showSummary(wagonSummaryService.getSummary(wagon.getNumber()));
    }

    private void showSummary(@Nullable WagonSummary summary) {
        if (summary == null || summary.repairCount() == 0) {
            summaryTotalText.setText(messageBundle.getMessage("summaryEmpty"));
            summaryByKindText.setText("");
            return;
        }
        summaryTotalText.setText(messageBundle.formatMessage("summaryTotal",
                datatypeFormatter.formatLong(summary.repairCount()),
                datatypeFormatter.formatBigDecimal(summary.totalCost()),
                datatypeFormatter.formatLocalDate(summary.lastRepairDate())));
        summaryByKindText.setText(summary.byKind().stream()
                .map(k -> messageBundle.formatMessage("summaryKind",
                        messages.getMessage(k.kind()),
                        datatypeFormatter.formatLong(k.repairCount()),
                        datatypeFormatter.formatBigDecimal(k.totalCost())))
                .collect(Collectors.joining("; ")));
    }
}
