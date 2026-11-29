package org.chenile.configuration.query.mcp;

import jakarta.servlet.http.HttpServletRequest;
import org.chenile.core.annotation.ChenileOperation;
import org.chenile.core.polymorph.ChenilePolymorph;
import org.chenile.mcp.model.ChenileMCP;
import org.chenile.query.model.SearchRequest;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class QueryMCPControllerTest {

    @Test
    void mcpQueryControllerExposesMcpAnnotations() throws NoSuchMethodException {
        Method search = QueryMCPController.class.getDeclaredMethod("search",
                HttpServletRequest.class, String.class, SearchRequest.class);

        ChenileMCP chenileMCP = search.getAnnotation(ChenileMCP.class);
        ChenileOperation chenileOperation = search.getAnnotation(ChenileOperation.class);
        ChenilePolymorph chenilePolymorph = search.getAnnotation(ChenilePolymorph.class);

        assertNotNull(chenileMCP);
        assertNotNull(chenileOperation);
        assertEquals("mcpQuerySearch", chenileOperation.contractName());
        assertNotNull(chenilePolymorph);
        assertEquals("queryPolymorph", chenilePolymorph.value());
    }
}
