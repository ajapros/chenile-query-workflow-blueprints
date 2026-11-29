package org.chenile.query.service.polymorph.impl;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.chenile.configuration.query.service.QueryDatasourcesProperties;
import org.chenile.configuration.query.service.QueryTenantResolver;
import org.chenile.core.context.ChenileExchange;
import org.chenile.core.context.ContextContainer;
import org.chenile.core.model.OperationDefinition;
import org.chenile.core.polymorph.ChenilePolymorphVariant;
import org.chenile.core.model.ParamDefinition;
import org.chenile.query.model.QueryMetadata;
import org.chenile.query.service.impl.QueryDefinitions;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class QueryPolymorphTest {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    public void queryDefinitionsExposeDiscoveredQueries() throws IOException {
        QueryDefinitions queryDefinitions = queryDefinitions();

        List<QueryMetadata> discovered = queryDefinitions.getAllDiscoveredQueryDefinitions();

        Assertions.assertEquals(2, discovered.size());
        Assertions.assertEquals(List.of("students", "AuthUser.reportees"),
                discovered.stream().map(QueryMetadata::getName).toList());
    }

    @Test
    public void queryPolymorphCreatesSchemaPerQuery() throws Exception {
        QueryDefinitions queryDefinitions = queryDefinitions();
        QueryPolymorph queryPolymorph = new QueryPolymorph(queryDefinitions);

        Map<String, JsonNode> schemasByQueryName = queryPolymorph.getVariants(null, operationDefinition()).stream()
                .collect(Collectors.toMap(
                        variant -> (String) variant.fixedParameterValues().get("queryName"),
                        variant -> readSchema(variant.parameterSchemas().get("searchRequest"))));

        JsonNode studentFilters = schemasByQueryName.get("students").path("properties").path("filters").path("properties");
        Assertions.assertTrue(studentFilters.has("id"));
        Assertions.assertTrue(studentFilters.has("name"));
        Assertions.assertTrue(studentFilters.has("branch"));
        Assertions.assertEquals("array", studentFilters.path("branch").path("type").asString());
        Assertions.assertEquals("string", studentFilters.path("name").path("type").asString());

        JsonNode reporteeFilters = schemasByQueryName.get("AuthUser.reportees").path("properties")
                .path("filters").path("properties");
        Assertions.assertTrue(reporteeFilters.has("userId"));
        Assertions.assertFalse(reporteeFilters.has("authId"));
    }

    @Test
    public void queryPolymorphNamesVariantsAfterTheOperationContractName() throws Exception {
        QueryPolymorph queryPolymorph = new QueryPolymorph(queryDefinitions());

        List<String> names = queryPolymorph.getVariants(null, operationDefinition()).stream()
                .map(variant -> variant.name()).toList();

        Assertions.assertEquals(List.of("querySearch_students", "querySearch_AuthUser_reportees"), names);
    }

    @Test
    public void eachVariantNeedsTheAclsOfItsQuery() throws Exception {
        Map<String, List<String>> authoritiesByQuery = new QueryPolymorph(queryDefinitions())
                .getVariants(null, operationDefinition()).stream()
                .collect(Collectors.toMap(variant -> (String) variant.fixedParameterValues().get("queryName"),
                        ChenilePolymorphVariant::authorities));
        Assertions.assertEquals(List.of("QUERY_READ", "QUERY_EXPORT"), authoritiesByQuery.get("students"));
    }

    @Test
    public void aRequestIsResolvedAgainstTheTenantsDefinition() throws Exception {
        QueryDefinitions overrides = new QueryDefinitions(new ClassPathResource[]{
                new ClassPathResource("org/chenile/samples/query/service/mapper/tenant-query-overrides.json")
        });
        ChenileExchange exchange = new ChenileExchange();
        exchange.setHeader("queryName", "tenant-overridden");

        ChenilePolymorphVariant tenant1 = new QueryPolymorph(overrides, tenantResolver("tenant1"))
                .resolveVariant(exchange, operationDefinition());
        ChenilePolymorphVariant tenant3 = new QueryPolymorph(overrides, tenantResolver("tenant3"))
                .resolveVariant(exchange, operationDefinition());

        Assertions.assertEquals(List.of("TENANT1_QUERY_READ"), tenant1.authorities());
        Assertions.assertEquals(List.of("BASE_QUERY_READ"), tenant3.authorities());
    }

    @Test
    public void aTenantOverrideDoesNotAddASecondVariant() throws Exception {
        QueryDefinitions overrides = new QueryDefinitions(new ClassPathResource[]{
                new ClassPathResource("org/chenile/samples/query/service/mapper/tenant-query-overrides.json")
        });

        Map<String, List<String>> authoritiesByName = new QueryPolymorph(overrides)
                .getVariants(null, operationDefinition()).stream()
                .collect(Collectors.toMap(ChenilePolymorphVariant::name, ChenilePolymorphVariant::authorities));

        Assertions.assertEquals(Map.of(
                "querySearch_tenant_overridden", List.of("BASE_QUERY_READ"),
                "querySearch_tenant_only", List.of("TENANT2_QUERY_READ")), authoritiesByName);
    }

    @Test
    public void anUnknownQueryResolvesToNoVariant() throws Exception {
        ChenileExchange exchange = new ChenileExchange();
        exchange.setHeader("queryName", "unknown-query");
        Assertions.assertNull(new QueryPolymorph(queryDefinitions(), tenantResolver("tenant1"))
                .resolveVariant(exchange, operationDefinition()));
    }

    private QueryTenantResolver tenantResolver(String tenant) {
        QueryDatasourcesProperties properties = new QueryDatasourcesProperties();
        properties.setDefaultTenantId("tenant1");
        ContextContainer contextContainer = mock(ContextContainer.class);
        when(contextContainer.getTenant()).thenReturn(tenant);
        return new QueryTenantResolver(properties, contextContainer);
    }

    private QueryDefinitions queryDefinitions() throws IOException {
        return new QueryDefinitions(new ClassPathResource[]{
                new ClassPathResource("org/chenile/samples/query/service/mapper/student.json")
        });
    }

    private OperationDefinition operationDefinition() {
        OperationDefinition operationDefinition = new OperationDefinition();
        ParamDefinition queryNameParam = new ParamDefinition();
        queryNameParam.setName("queryName");
        queryNameParam.setParamClass(String.class);

        ParamDefinition searchRequestParam = new ParamDefinition();
        searchRequestParam.setName("searchRequest");
        searchRequestParam.setParamClass(Object.class);

        operationDefinition.setParams(List.of(queryNameParam, searchRequestParam));
        operationDefinition.setContractName("querySearch");
        return operationDefinition;
    }

    private JsonNode readSchema(String schema) {
        return OBJECT_MAPPER.readTree(schema);
    }
}
