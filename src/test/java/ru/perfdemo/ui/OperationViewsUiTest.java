package ru.perfdemo.ui;

import com.vaadin.flow.component.html.Span;
import io.jmix.core.DataManager;
import io.jmix.core.security.SystemAuthenticator;
import io.jmix.flowui.ViewNavigators;
import io.jmix.flowui.component.combobox.EntityComboBox;
import io.jmix.flowui.component.datepicker.TypedDatePicker;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.testassist.FlowuiTestAssistConfiguration;
import io.jmix.flowui.testassist.UiTest;
import io.jmix.flowui.testassist.UiTestUtils;
import io.jmix.flowui.view.View;
import io.jmix.flowui.view.ViewControllerUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.perfdemo.PerformanceDemoApplication;
import ru.perfdemo.entity.Depot;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairStatus;
import ru.perfdemo.registry.OwnerRegistryClient;
import ru.perfdemo.view.repair.RepairDetailView;
import ru.perfdemo.entity.RepairCostReportRow;
import ru.perfdemo.test_support.DepotTestData;
import ru.perfdemo.view.recalc.RepairCostRecalcView;
import ru.perfdemo.view.repairimport.RepairImportView;
import ru.perfdemo.view.report.RepairCostReportView;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@UiTest
@SpringBootTest(classes = {PerformanceDemoApplication.class, FlowuiTestAssistConfiguration.class})
@ActiveProfiles("test")
class OperationViewsUiTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    ViewNavigators viewNavigators;
    @Autowired
    SystemAuthenticator systemAuthenticator;

    @MockitoBean
    OwnerRegistryClient ownerRegistryClient;

    DepotTestData data;

    @BeforeEach
    void setUp() {
        data = new DepotTestData(dataManager).create();
    }

    @AfterEach
    void tearDown() {
        data.cleanup();
    }

    @Test
    void masterBuildsRepairCostReportInBackground() {
        systemAuthenticator.runWithUser("master", () -> {
            RepairCostReportView view = open(RepairCostReportView.class);
            JmixButton buildButton = UiTestUtils.getComponent(view, "buildButton");

            buildButton.click();

            // Справка строится фоновой задачей: обработчик кнопки только открывает окно ожидания
            assertThat(UiTestUtils.getOpenedDialogs()).isNotEmpty();
            CollectionContainer<RepairCostReportRow> rowsDc =
                    ViewControllerUtils.getViewData(view).getContainer("rowsDc");
            assertThat(rowsDc).isNotNull();
        });
    }

    @Test
    void masterRecalculatesCostOfDepotRepairs() {
        systemAuthenticator.runWithUser("master", () -> {
            RepairCostRecalcView view = open(RepairCostRecalcView.class);
            EntityComboBox<Depot> depotField = UiTestUtils.getComponent(view, "depotField");
            TypedDatePicker<LocalDate> fromField = UiTestUtils.getComponent(view, "fromField");
            JmixButton startButton = UiTestUtils.getComponent(view, "startButton");
            depotField.setValue(data.depot);
            fromField.setTypedValue(data.repair.getStartDate());

            startButton.click();

            Span resultText = UiTestUtils.getComponent(view, "resultText");
            assertThat(resultText.getText()).isNotEmpty();
        });
    }

    @Test
    void masterOpensRepairImportAndIsAskedForAFile() {
        systemAuthenticator.runWithUser("master", () -> {
            RepairImportView view = open(RepairImportView.class);
            JmixButton importButton = UiTestUtils.getComponent(view, "importButton");

            importButton.click();

            assertThat(UiTestUtils.getOpenedDialogs()).isEmpty();
            assertThat(UiTestUtils.getLastOpenedNotification()).isNotNull();
        });
    }

    @Test
    void masterClosesRepairFromItsCard() {
        systemAuthenticator.runWithUser("master", () -> {
            viewNavigators.detailView(UiTestUtils.getCurrentView(), Repair.class)
                    .withViewClass(RepairDetailView.class)
                    .editEntity(data.repair)
                    .navigate();
            RepairDetailView view = UiTestUtils.getCurrentView();
            JmixButton closeRepairButton = UiTestUtils.getComponent(view, "closeRepairButton");
            assertThat(closeRepairButton.isEnabled()).isTrue();

            closeRepairButton.click();

            assertThat(view.getEditedEntity().getStatus()).isEqualTo(RepairStatus.CLOSED);
            assertThat(closeRepairButton.isEnabled()).isFalse();
            assertThat(UiTestUtils.getLastOpenedNotification()).isNotNull();
            verify(ownerRegistryClient).repairClosed(any());
        });
    }

    private <V extends View<?>> V open(Class<V> viewClass) {
        viewNavigators.view(UiTestUtils.getCurrentView(), viewClass).navigate();
        View<?> view = UiTestUtils.getCurrentView();
        assertThat(view).isInstanceOf(viewClass);
        return viewClass.cast(view);
    }
}
