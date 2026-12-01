package ru.perfdemo.ui;

import io.jmix.core.DataManager;
import io.jmix.core.security.SystemAuthenticator;
import io.jmix.flowui.ViewNavigators;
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
import ru.perfdemo.PerformanceDemoApplication;
import ru.perfdemo.entity.RepairCostReportRow;
import ru.perfdemo.test_support.DepotTestData;
import ru.perfdemo.view.report.RepairCostReportView;

import static org.assertj.core.api.Assertions.assertThat;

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

    private <V extends View<?>> V open(Class<V> viewClass) {
        viewNavigators.view(UiTestUtils.getCurrentView(), viewClass).navigate();
        View<?> view = UiTestUtils.getCurrentView();
        assertThat(view).isInstanceOf(viewClass);
        return viewClass.cast(view);
    }
}
