package ru.perfdemo.ui;

import io.jmix.core.DataManager;
import io.jmix.core.EntityStates;
import io.jmix.core.security.SystemAuthenticator;
import io.jmix.flowui.ViewNavigators;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.testassist.FlowuiTestAssistConfiguration;
import io.jmix.flowui.testassist.UiTest;
import io.jmix.flowui.testassist.UiTestUtils;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.View;
import io.jmix.flowui.view.ViewControllerUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.perfdemo.PerformanceDemoApplication;
import ru.perfdemo.entity.Depot;
import ru.perfdemo.entity.Owner;
import ru.perfdemo.entity.PartReplacement;
import ru.perfdemo.entity.PartType;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairWork;
import ru.perfdemo.entity.Wagon;
import ru.perfdemo.entity.WagonType;
import ru.perfdemo.entity.WorkType;
import ru.perfdemo.test_support.DepotTestData;
import ru.perfdemo.view.depot.DepotDetailView;
import ru.perfdemo.view.depot.DepotListView;
import ru.perfdemo.view.owner.OwnerDetailView;
import ru.perfdemo.view.owner.OwnerListView;
import ru.perfdemo.view.partreplacement.PartReplacementDetailView;
import ru.perfdemo.view.parttype.PartTypeDetailView;
import ru.perfdemo.view.parttype.PartTypeListView;
import ru.perfdemo.view.repair.RepairDetailView;
import ru.perfdemo.view.repair.RepairListView;
import ru.perfdemo.view.repairwork.RepairWorkDetailView;
import ru.perfdemo.view.wagon.WagonDetailView;
import ru.perfdemo.view.wagon.WagonListView;
import ru.perfdemo.view.wagontype.WagonTypeDetailView;
import ru.perfdemo.view.wagontype.WagonTypeListView;
import ru.perfdemo.view.worktype.WorkTypeDetailView;
import ru.perfdemo.view.worktype.WorkTypeListView;

import static org.assertj.core.api.Assertions.assertThat;

@UiTest
@SpringBootTest(classes = {PerformanceDemoApplication.class, FlowuiTestAssistConfiguration.class})
@ActiveProfiles("test")
class DepotViewsUiTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    ViewNavigators viewNavigators;
    @Autowired
    SystemAuthenticator systemAuthenticator;
    @Autowired
    EntityStates entityStates;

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
    void adminOpensAllViews() {
        systemAuthenticator.runWithUser("admin", this::openAllViews);
    }

    @Test
    void masterOpensAllViews() {
        systemAuthenticator.runWithUser("master", this::openAllViews);
    }

    @Test
    void repairListLoadsWagonOwnerWithTheRepair() {
        systemAuthenticator.runWithUser("master", () -> {
            RepairListView view = openList(RepairListView.class);
            CollectionContainer<Repair> repairsDc = ViewControllerUtils.getViewData(view).getContainer("repairsDc");
            Repair repair = repairsDc.getItems().stream()
                    .filter(r -> r.getId().equals(data.repair.getId()))
                    .findFirst()
                    .orElseThrow();

            // Собственник обязан прийти вместе со страницей списка, иначе колонка дозагружает его на каждую строку
            assertThat(entityStates.isLoaded(repair, "wagon")).isTrue();
            assertThat(entityStates.isLoaded(repair.getWagon(), "owner")).isTrue();
            assertThat(repair.getWagon().getOwner().getName()).isEqualTo(data.owner.getName());
        });
    }

    @Test
    void wagonDetailShowsInstalledPartsAndRepairHistory() {
        systemAuthenticator.runWithUser("master", () -> {
            viewNavigators.detailView(UiTestUtils.getCurrentView(), Wagon.class)
                    .withViewClass(WagonDetailView.class)
                    .editEntity(data.wagon)
                    .navigate();
            WagonDetailView view = UiTestUtils.getCurrentView();

            DataGrid<?> parts = UiTestUtils.getComponent(view, "partsDataGrid");
            DataGrid<?> repairs = UiTestUtils.getComponent(view, "repairsDataGrid");
            assertThat(parts.getItems().getItems()).hasSize(1);
            assertThat(repairs.getItems().getItems()).hasSize(1);
        });
    }

    @Test
    void repairDetailShowsWorksAndPartReplacements() {
        systemAuthenticator.runWithUser("master", () -> {
            RepairDetailView view = openDetail(Repair.class, RepairDetailView.class, data.repair);

            DataGrid<?> works = UiTestUtils.getComponent(view, "worksDataGrid");
            DataGrid<?> replacements = UiTestUtils.getComponent(view, "partReplacementsDataGrid");
            assertThat(works.getItems().getItems()).hasSize(2);
            assertThat(replacements.getItems().getItems()).hasSize(1);
            assertThat(view.getEditedEntity().getCost()).isEqualByComparingTo("2451.50");
        });
    }

    private void openAllViews() {
        openList(RepairListView.class);
        openList(WagonListView.class);
        openList(DepotListView.class);
        openList(OwnerListView.class);
        openList(WagonTypeListView.class);
        openList(PartTypeListView.class);
        openList(WorkTypeListView.class);

        openDetail(Repair.class, RepairDetailView.class, data.repair);
        openDetail(Wagon.class, WagonDetailView.class, data.wagon);
        openDetail(Depot.class, DepotDetailView.class, data.depot);
        openDetail(Owner.class, OwnerDetailView.class, data.owner);
        openDetail(WagonType.class, WagonTypeDetailView.class, data.wagonType);
        openDetail(PartType.class, PartTypeDetailView.class, data.partType);
        openDetail(WorkType.class, WorkTypeDetailView.class, data.workType);

        RepairWork work = data.repair.getWorks().getFirst();
        openDetail(RepairWork.class, RepairWorkDetailView.class, work);
        PartReplacement replacement = data.repair.getPartReplacements().getFirst();
        openDetail(PartReplacement.class, PartReplacementDetailView.class, replacement);
    }

    private <V extends StandardListView<?>> V openList(Class<V> viewClass) {
        viewNavigators.view(UiTestUtils.getCurrentView(), viewClass).navigate();
        View<?> view = UiTestUtils.getCurrentView();
        assertThat(view).isInstanceOf(viewClass);
        return viewClass.cast(view);
    }

    private <E, V extends View<?>> V openDetail(Class<E> entityClass, Class<V> viewClass, E entity) {
        viewNavigators.detailView(UiTestUtils.getCurrentView(), entityClass)
                .withViewClass(viewClass)
                .editEntity(entity)
                .navigate();
        View<?> view = UiTestUtils.getCurrentView();
        assertThat(view).isInstanceOf(viewClass);
        return viewClass.cast(view);
    }
}
