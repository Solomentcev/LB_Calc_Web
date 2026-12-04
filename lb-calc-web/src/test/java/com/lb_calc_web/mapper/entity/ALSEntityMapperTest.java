package com.lb_calc_web.mapper.entity;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.entity.ALSEntity;
import com.lb_calc_web.entity.ALSModuleEntity;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.entity.ModuleEntity;

import java.lang.reflect.Field;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ALSEntityMapperTest {

    private static com.lb_calc_web.entity.ModuleEntity toEntity(
            com.lb_calc_web.domain.model.Module module
    ) {
        return ModuleEntityMapper.toEntity(module, java.util.Map.of());
    }

    private static ALSEntity toEntity(ALS domain) {
        List<ModuleEntity> modules = domain.getModules().stream()
                .map(ALSEntityMapperTest::toEntity)
                .toList();
        return ALSEntityMapper.toEntity(domain, modules);
    }

    @Test
    void roundTrip_shouldPreserveModuleCompositionAndPhysicalOrder() {
        ALS domain = TestDataFactory.validALS(null);

        ALSEntity entity = toEntity(domain);

        assertEquals(domain.getModules().size(), entity.getModules().size());

        for (int i = 0; i < entity.getModules().size(); i++) {
            assertEquals(i, entity.getModules().get(i).getModuleOrder());
        }

        ALS restored = ALSEntityMapper.toDomain(entity, TestDataFactory.createSizeBounds());

        assertEquals(domain, restored);
        assertEquals(domain.getModules(), restored.getModules());
    }

    @Test
    void roundTrip_shouldPersistAlsFunctionalConfigurationIndependentlyOfModuleConfiguration() {
        ALS domain = TestDataFactory.validALS(null);
        var expected = new com.lb_calc_web.domain.model.FunctionalConfiguration(
                com.lb_calc_web.domain.equipment.DisplayPurpose.INCH_17,
                java.util.Set.of(
                        com.lb_calc_web.domain.equipment.AccessPurpose.RFID,
                        com.lb_calc_web.domain.equipment.AccessPurpose.QR_CODE
                ),
                com.lb_calc_web.domain.equipment.PaymentPurpose.CARDS_AND_CASH,
                com.lb_calc_web.domain.equipment.PrinterPurpose.PRESENT
        );
        domain.setFunctionalConfiguration(expected);

        ALSEntity entity = toEntity(domain);

        assertEquals(expected.getDisplay(), entity.getDisplayPurpose());
        assertEquals(expected.getAccess(), entity.getAccessPurposes());
        assertEquals(expected.getPayment(), entity.getPaymentPurpose());
        assertEquals(expected.getPrinter(), entity.getPrinterPurpose());

        var independentAlsConfiguration =
                new com.lb_calc_web.domain.model.FunctionalConfiguration(
                        com.lb_calc_web.domain.equipment.DisplayPurpose.INCH_19,
                        java.util.Set.of(com.lb_calc_web.domain.equipment.AccessPurpose.PIN),
                        com.lb_calc_web.domain.equipment.PaymentPurpose.CASH,
                        com.lb_calc_web.domain.equipment.PrinterPurpose.OTHER
                );
        entity.setDisplayPurpose(independentAlsConfiguration.getDisplay());
        entity.setAccessPurposes(independentAlsConfiguration.getAccess());
        entity.setPaymentPurpose(independentAlsConfiguration.getPayment());
        entity.setPrinterPurpose(independentAlsConfiguration.getPrinter());

        ALS restored = ALSEntityMapper.toDomain(entity, TestDataFactory.createSizeBounds());

        assertEquals(independentAlsConfiguration, restored.getFunctionalConfiguration());
        assertEquals(
                independentAlsConfiguration,
                restored.getControlModule().getControlConfiguration().getFunctionalConfiguration()
        );
    }

    @Test
    void updateEntity_shouldReuseUnchangedModuleAssociations() {
        ALS domain = TestDataFactory.validALS(null);
        ALSEntity entity = toEntity(domain);

        var originalAssociations = List.copyOf(entity.getModules());

        List<ModuleEntity> resolvedModules = originalAssociations.stream()
                .map(com.lb_calc_web.entity.ALSModuleEntity::getModule)
                .toList();
        ALSEntityMapper.updateEntity(domain, entity, resolvedModules);

        assertEquals(originalAssociations.size(), entity.getModules().size());
        for (int i = 0; i < originalAssociations.size(); i++) {
            assertSame(originalAssociations.get(i), entity.getModules().get(i));
        }
    }

    @Test
    void toDomain_shouldPreserveStoredTextAndRecalculateDerivedWidth() {
        ALS expected = TestDataFactory.validALS(null);
        ALSEntity entity = toEntity(expected);
        entity.setName("Устаревшее название");
        entity.setDescription("Устаревшее описание");
        entity.getModules().forEach(module -> {
            module.getModule().setName("Сохранённое название модуля");
            module.getModule().setDescription("Сохранённое описание модуля");
        });
        entity.setWidth(entity.getWidth() + 1);

        ALS restored = ALSEntityMapper.toDomain(entity, TestDataFactory.createSizeBounds());

        assertEquals("Устаревшее название", restored.getName());
        assertEquals("Устаревшее описание", restored.getDescription());
        assertEquals(expected.getWidth(), restored.getWidth());
        assertTrue(restored.getModules().stream().allMatch(module ->
                "Сохранённое название модуля".equals(module.getName())
                        && "Сохранённое описание модуля".equals(module.getDescription())));
        assertEquals(expected, restored);
    }

    @Test
    void updateEntity_shouldReplaceAssociationsWhenPhysicalOrderChanges() {
        ALSEntity entity = toEntity(TestDataFactory.validALS(null));
        var originalAssociations = List.copyOf(entity.getModules());
        List<com.lb_calc_web.entity.ModuleEntity> reorderedModules = List.of(
                originalAssociations.get(1).getModule(),
                originalAssociations.get(0).getModule(),
                originalAssociations.get(2).getModule()
        );

        entity.synchronizeModules(reorderedModules);

        assertEquals(originalAssociations.size(), entity.getModules().size());
        for (int i = 0; i < entity.getModules().size(); i++) {
            assertEquals(i, entity.getModules().get(i).getModuleOrder());
        }
        assertNotSame(originalAssociations.get(0), entity.getModules().get(0));
        assertNotSame(originalAssociations.get(1), entity.getModules().get(1));
        assertSame(originalAssociations.get(2), entity.getModules().get(2));
    }

    @Test
    void toEntity_shouldRejectResolvedModuleListWithWrongSize() {
        ALS domain = TestDataFactory.validALS(null);
        List<ModuleEntity> modules = domain.getModules().stream()
                .map(ALSEntityMapperTest::toEntity)
                .toList();

        assertThrows(
                IllegalArgumentException.class,
                () -> ALSEntityMapper.toEntity(domain, modules.subList(0, modules.size() - 1))
        );
    }

    @Test
    void synchronizeModules_shouldReplaceExactSecondOccurrenceOfSameCatalogModule() throws Exception {
        ALSEntity entity = new ALSEntity();
        LBEntity originalModule = new LBEntity();
        LBEntity replacementModule = new LBEntity();
        entity.addModule(originalModule, 0);
        entity.addModule(originalModule, 1);

        ALSModuleEntity firstOccurrence = entity.getModules().get(0);
        ALSModuleEntity secondOccurrence = entity.getModules().get(1);
        setAssociationId(firstOccurrence, 101L);
        setAssociationId(secondOccurrence, 102L);

        entity.synchronizeModules(List.of(replacementModule), List.of(102L));

        assertEquals(1, entity.getModules().size());
        assertSame(secondOccurrence, entity.getModules().get(0));
        assertEquals(102L, entity.getModules().get(0).getId());
        assertSame(replacementModule, entity.getModules().get(0).getModule());
    }

    @Test
    void synchronizeModules_shouldRemoveExactSecondOccurrenceOfSameCatalogModule() throws Exception {
        ALSEntity entity = new ALSEntity();
        LBEntity sameModule = new LBEntity();
        entity.addModule(sameModule, 0);
        entity.addModule(sameModule, 1);

        ALSModuleEntity firstOccurrence = entity.getModules().get(0);
        ALSModuleEntity secondOccurrence = entity.getModules().get(1);
        setAssociationId(firstOccurrence, 201L);
        setAssociationId(secondOccurrence, 202L);

        entity.synchronizeModules(List.of(sameModule), List.of(202L));

        assertEquals(1, entity.getModules().size());
        assertSame(secondOccurrence, entity.getModules().get(0));
        assertEquals(202L, entity.getModules().get(0).getId());
    }

    @Test
    void synchronizeModules_shouldReuseAssociationWhenModuleIsProxySubclass() throws Exception {
        ALSEntity entity = new ALSEntity();
        LBEntity storedModule = new LBEntity();
        LBEntity proxyModule = new ModuleProxy();
        setModuleId(storedModule, 17L);
        setModuleId(proxyModule, 17L);
        entity.addModule(storedModule, 0);

        var originalAssociation = entity.getModules().get(0);
        entity.synchronizeModules(List.of(proxyModule));

        assertSame(originalAssociation, entity.getModules().get(0));
    }

    @Test
    void synchronizeModules_shouldNotReuseAssociationForDifferentTypesWithSameId() throws Exception {
        ALSEntity entity = new ALSEntity();
        LBEntity storedLb = new LBEntity();
        LCEntity replacementLc = LCEntity.create();
        setModuleId(storedLb, 17L);
        setModuleId(replacementLc, 17L);
        entity.addModule(storedLb, 0);
        var originalAssociation = entity.getModules().get(0);

        entity.synchronizeModules(List.of(replacementLc));

        assertEquals(1, entity.getModules().size());
        assertNotSame(originalAssociation, entity.getModules().get(0));
        assertInstanceOf(LCEntity.class, entity.getModules().get(0).getModule());
    }

    private static void setAssociationId(ALSModuleEntity association, Long id) throws Exception {
        Field field = ALSModuleEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(association, id);
    }

    private static void setModuleId(ModuleEntity module, Long id) throws Exception {
        Field field = ModuleEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(module, id);
    }

    private static class ModuleProxy extends LBEntity {
    }

}
