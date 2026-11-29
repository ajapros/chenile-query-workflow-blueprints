package org.chenile.configuration.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.chenile.core.annotation.ChenileOperation;
import org.chenile.core.polymorph.ChenilePolymorph;
import org.chenile.query.model.SearchRequest;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The base query controller publishes its polymorphic contract (one variant per query), which is
 * transport-neutral, but is not itself exposed over MCP; that is the job of the optional query-mcp module.
 */
class QueryControllerMcpAnnotationTest {

    @Test
    void baseQueryControllerIsNotExposedOverMcp() throws NoSuchMethodException {
        for (Annotation annotation : search().getAnnotations()) {
            assertFalse(annotation.annotationType().getName().equals("org.chenile.mcp.model.ChenileMCP"));
        }
    }

    @Test
    void baseQueryControllerPublishesThePolymorphicQueryContract() throws NoSuchMethodException {
        Method search = search();
        ChenileOperation operation = search.getAnnotation(ChenileOperation.class);
        ChenilePolymorph polymorph = search.getAnnotation(ChenilePolymorph.class);

        assertNotNull(operation);
        assertEquals("querySearch", operation.contractName());
        assertNotNull(polymorph);
        assertEquals("queryPolymorph", polymorph.value());
    }

    private Method search() throws NoSuchMethodException {
        return QueryController.class.getDeclaredMethod("search",
                HttpServletRequest.class, String.class, SearchRequest.class);
    }
}
