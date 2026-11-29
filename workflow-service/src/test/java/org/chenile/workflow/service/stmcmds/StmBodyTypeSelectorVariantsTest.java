package org.chenile.workflow.service.stmcmds;

import org.chenile.core.model.ChenileServiceDefinition;
import org.chenile.core.model.HttpBindingType;
import org.chenile.core.model.OperationDefinition;
import org.chenile.core.model.ParamDefinition;
import org.chenile.core.polymorph.ChenilePolymorphVariant;
import org.chenile.stm.impl.STMActionsInfoProvider;
import org.chenile.stm.model.EventInformation;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;

import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The workflow body type selector lists one variant per event, guarded by the event's acls. */
class StmBodyTypeSelectorVariantsTest {
    static class AssignPayload {
    }

    static class ResolvePayload {
    }

    @Test
    void listsOneVariantPerEventWithItsPayloadTypeAndAcls() {
        STMActionsInfoProvider infoProvider = mock(STMActionsInfoProvider.class);
        EventInformation assign = mock(EventInformation.class);
        when(assign.getMetadata()).thenReturn(Map.of("acls", "issue.assign, issue.admin"));
        when(infoProvider.getEventInformation("assign")).thenReturn(assign);

        List<ChenilePolymorphVariant> variants = selector(infoProvider).getVariants(null, processById());

        assertEquals(List.of("issueService_processById_assign", "issueService_processById_resolve"),
                variants.stream().map(ChenilePolymorphVariant::name).toList());
        ChenilePolymorphVariant assignVariant = variants.get(0);
        assertEquals("Assign the issue", assignVariant.description());
        assertEquals(Map.of("eventID", "assign"), assignVariant.fixedParameterValues());
        assertEquals(AssignPayload.class, assignVariant.parameterTypes().get("payload"));
        assertEquals(List.of("issue.assign", "issue.admin"), assignVariant.authorities());
        assertTrue(variants.get(1).authorities().isEmpty());
    }

    @Test
    void anEventWithoutAclsNeedsTheDefaultAclWhenRequired() {
        STMActionsInfoProvider infoProvider = mock(STMActionsInfoProvider.class);
        EventInformation assign = mock(EventInformation.class);
        when(assign.getMetadata()).thenReturn(Map.of("acls", "issue.assign"));
        when(infoProvider.getEventInformation("assign")).thenReturn(assign);
        StmBodyTypeSelector selector = selector(infoProvider);
        selector.setDefaultAclRequired(true);
        ChenileServiceDefinition service = new ChenileServiceDefinition();
        service.setName("_issueStateEntityService_");

        List<ChenilePolymorphVariant> variants = selector.getVariants(service, processById());

        assertEquals(List.of("issue.assign"), variants.get(0).authorities());
        assertEquals(List.of("_issuestateentityservice__resolve"), variants.get(1).authorities());
    }

    @Test
    void anOperationWithoutAnEventParameterIsNotPolymorphic() {
        OperationDefinition create = new OperationDefinition();
        create.setParams(List.of(param("entity", HttpBindingType.BODY)));
        assertTrue(selector(mock(STMActionsInfoProvider.class)).getVariants(null, create).isEmpty());
    }

    private StmBodyTypeSelector selector(STMActionsInfoProvider infoProvider) {
        Map<String, StmBodyTypeSelector.EventData> configs = new LinkedHashMap<>();
        configs.put("assign", new StmBodyTypeSelector.EventData("Assign the issue", typeReference(AssignPayload.class)));
        configs.put("resolve", new StmBodyTypeSelector.EventData(null, typeReference(ResolvePayload.class)));
        return new StmBodyTypeSelector(infoProvider) {
            @Override
            public Map<String, EventData> getConfigs() {
                return configs;
            }
        };
    }

    private OperationDefinition processById() {
        OperationDefinition od = new OperationDefinition();
        od.setContractName("issueService_processById");
        od.setParams(List.of(param("id", HttpBindingType.HEADER), param("eventID", HttpBindingType.HEADER),
                param("payload", HttpBindingType.BODY)));
        return od;
    }

    private ParamDefinition param(String name, HttpBindingType type) {
        ParamDefinition param = new ParamDefinition();
        param.setName(name);
        param.setType(type);
        return param;
    }

    private TypeReference<?> typeReference(Class<?> type) {
        return new TypeReference<Object>() {
            @Override
            public Type getType() {
                return type;
            }
        };
    }
}
