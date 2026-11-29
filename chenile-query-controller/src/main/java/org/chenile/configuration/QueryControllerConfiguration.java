package org.chenile.configuration;

import org.chenile.configuration.query.service.QueryTenantResolver;
import org.chenile.query.service.impl.QueryDefinitions;
import org.chenile.query.service.polymorph.impl.QueryPolymorph;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the transport-neutral polymorphic contract for Chenile Query controllers.
 */
@Configuration
public class QueryControllerConfiguration {

    @Bean("queryPolymorph")
    QueryPolymorph queryPolymorph(@Autowired @Qualifier("queryDefinitions") QueryDefinitions queryDefinitions,
                                  @Autowired QueryTenantResolver queryTenantResolver) {
        return new QueryPolymorph(queryDefinitions, queryTenantResolver);
    }
}
