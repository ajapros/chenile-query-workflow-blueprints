package org.chenile.workflow.service.stmcmds;

import org.chenile.core.context.ChenileExchange;
import org.chenile.core.model.ChenileServiceDefinition;
import org.chenile.core.model.HttpBindingType;
import org.chenile.core.model.OperationDefinition;
import org.chenile.core.model.ParamDefinition;
import org.chenile.core.polymorph.ChenilePolymorphProvider;
import org.chenile.core.polymorph.ChenilePolymorphVariant;
import org.chenile.owiz.Command;
import org.chenile.stm.StateEntity;
import org.chenile.stm.impl.STMActionsInfoProvider;
import org.chenile.stm.model.EventInformation;
import org.chenile.utils.entity.service.EntityStore;
import org.chenile.workflow.service.impl.StateEntityServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.type.TypeReference;

import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Selects the body type of the {@link ChenileExchange} based on the event Id passed
 * This should be used as the body type selector for the {@link StateEntityServiceImpl#process(org.chenile.stm.StateEntity, String, Object)}
 * method. Will work with all subclasses.
 * Assumptions:<br/>
 * <ol>
 * <li>Second parameter for the process method will be mapped to a header parameter called "eventId".
 * <li>The body type has been defined in the stm in a states/event-information section. eventId must be mapped to
 * meta attribute called "meta-bodyType"
 * </ol>
 * <p>It is also the {@link ChenilePolymorphProvider} of the operation it types: one variant per workflow event whose
 * payload type is known, selected by the <code>eventID</code> parameter, named
 * <code>&lt;contractName&gt;_&lt;eventId&gt;</code>, described by the transition's <code>meta-description</code>,
 * and guarded by the event's <code>acls</code> (comma separated). So a workflow's MCP tools, OpenAPI paths and
 * per-event authorities all come from its states definition, with no extra beans.</p>
 * <p>With {@link #setDefaultAclRequired(boolean) the default ACL} on, an event without <code>acls</code> needs the
 * authority <code>&lt;service bean name&gt;_&lt;eventId&gt;</code> (lower case), where the service bean name is the
 * service's configured implementation bean.</p>
 * @author Raja Shankar Kolluru
 *
 */
	public class StmBodyTypeSelector implements Command<ChenileExchange>, ChenilePolymorphProvider {
		private static final Logger logger = LoggerFactory.getLogger(StmBodyTypeSelector.class);
		private STMTransitionActionResolver stmTransitionActionResolver = null;
		private final STMActionsInfoProvider stmActionsInfoProvider;
		private EntityStore<? extends StateEntity> entityStore = null;

		public record EventData(String description, TypeReference<?> typeReference){}
		private  Map<String, EventData> configs = null;
		private boolean defaultAclRequired = false;

	public StmBodyTypeSelector(STMActionsInfoProvider stmActionsInfoProvider) {
		this.stmActionsInfoProvider = stmActionsInfoProvider;
	}
	public StmBodyTypeSelector(STMActionsInfoProvider stmActionsInfoProvider,
							   STMTransitionActionResolver stmTransitionActionResolver) {
		this.stmActionsInfoProvider = stmActionsInfoProvider;
		this.stmTransitionActionResolver = stmTransitionActionResolver;
	}

	public StmBodyTypeSelector(STMActionsInfoProvider stmActionsInfoProvider,
							   STMTransitionActionResolver stmTransitionActionResolver,
							   EntityStore<? extends StateEntity> entityStore) {
		this.stmActionsInfoProvider = stmActionsInfoProvider;
		this.stmTransitionActionResolver = stmTransitionActionResolver;
		this.entityStore = entityStore;
	}

		public void storeBodyTypeSelector(){
			if (configs == null) configs = new LinkedHashMap<>();

			stmActionsInfoProvider.getStmFlowStore().getAllFlows().forEach(e->{
				e.getStates().forEach((k,v) -> {
						v.getTransitions().forEach((key, t) -> {
                            TypeReference<?> payload = checkIfPayloadTypeCanBeDerived(key);
                            if (payload != null) {
                                EventData eventData = new EventData(t.getMetadata().get("description"), payload);
                                configs.put(key, eventData);
                            }
                        });
	            });
			});
		}

	@Override
	public void execute(ChenileExchange exchange) throws Exception {
		String eventId = exchange.getHeader("eventID",String.class);
		StateEntity entity = resolveEntity(exchange);
		TypeReference<?> typeReference = getPayloadBodyType(eventId, entity);
		if (null != typeReference) {
			exchange.setBodyType(typeReference);
		}
	}

	public  TypeReference<?> getPayloadBodyType(String eventId) throws ClassNotFoundException {
		return getPayloadBodyType(eventId, null);
	}

	public  TypeReference<?> getPayloadBodyType(String eventId, StateEntity entity) throws ClassNotFoundException {
		TypeReference<?> derivedType = checkIfPayloadTypeCanBeDerived(eventId, entity);
		if (derivedType != null) return derivedType;
		EventInformation eventInformation = stmActionsInfoProvider.getEventInformation(eventId);
		if (null != eventInformation &&
				eventInformation.getMetadata().get("bodyType")!=null) {
			String bodyTypeClass = (String)eventInformation.getMetadata().get("bodyType");
			Class<?> bodyType = Class.forName(bodyTypeClass);
			return new TypeReference<>() {

				@Override
				public Type getType() {
					return bodyType;
				}

			};
		}
		return checkIfPayloadTypeCanBeDerived(eventId, null);
	}


	/**
	 *
	 * This method works only if the eventID is the same as the name of the STMTransitionAction in
	 * the bean factory. It only works if the STMTransitionAction extends {@link AbstractSTMTransitionAction}.
	 * It computes the body type from the second argument of the {@link AbstractSTMTransitionAction#transitionTo} method that was
	 * overridden by the transition action.</p>
	 */
	private TypeReference<?> checkIfPayloadTypeCanBeDerived(String eventId, StateEntity entity) {
		if (stmTransitionActionResolver == null) return null;
		try{
			Object bean = stmTransitionActionResolver.getBean(eventId, entity);
			if (bean == null) return null;
			if (!AbstractSTMTransitionAction.class.isAssignableFrom(bean.getClass()))return null;
			Method[] methods = bean.getClass().getDeclaredMethods();
			for (Method m: methods){
				if (!m.getName().equals("transitionTo"))continue;
				if (m.isBridge()) continue;
				Type[] types = m.getGenericParameterTypes();
				return new TypeReference<Object>() {
					@Override
					public Type getType() {
						return types[1];
					}
				};
			}

		}catch(Exception e){
			logger.warn("Unable to derive payload type for eventId {}", eventId, e);
		}
		return null;
	}

	private TypeReference<?> checkIfPayloadTypeCanBeDerived(String eventId) {
		return checkIfPayloadTypeCanBeDerived(eventId, null);
	}

	private StateEntity resolveEntity(ChenileExchange exchange) {
		if (entityStore == null) return null;
		String id = exchange.getHeader("id", String.class);
		if (id == null) return null;
		try {
			return entityStore.retrieve(id);
		} catch (Exception e) {
			logger.warn("Unable to resolve entity for id {}", id, e);
			return null;
		}
	}

	/**
	 * Whether an event without <code>acls</code> needs the default authority
	 * <code>&lt;service bean name&gt;_&lt;eventId&gt;</code> (lower case). Off by default.
	 */
	public void setDefaultAclRequired(boolean defaultAclRequired) {
		this.defaultAclRequired = defaultAclRequired;
	}

	@Override
	public List<ChenilePolymorphVariant> getVariants(ChenileServiceDefinition serviceDefinition,
			OperationDefinition operationDefinition) {
		String eventParam = parameterName(operationDefinition, false);
		String bodyParam = parameterName(operationDefinition, true);
		if (eventParam == null || bodyParam == null) return List.of();
		List<ChenilePolymorphVariant> variants = new ArrayList<>();
		getConfigs().forEach((eventId, eventData) -> variants.add(new ChenilePolymorphVariant(
				variantName(operationDefinition, eventId),
				eventData.description(),
				Map.<String, Type>of(bodyParam, eventData.typeReference().getType()),
				Map.of(),
				eventData.description() == null ? Map.of() : Map.of(bodyParam, eventData.description()),
				Map.of(eventParam, eventId),
				null,
				authorities(serviceDefinition, eventId))));
		return variants;
	}

	/** The BODY parameter, or the eventID parameter (matched case-insensitively), of the operation. */
	private String parameterName(OperationDefinition operationDefinition, boolean body) {
		if (operationDefinition.getParams() == null) return null;
		for (ParamDefinition param : operationDefinition.getParams()) {
			boolean isBody = param.getType() == HttpBindingType.BODY;
			if (body && isBody) return param.getName();
			if (!body && !isBody && "eventID".equalsIgnoreCase(param.getName())) return param.getName();
		}
		return null;
	}

	/**
	 * The event's <code>acls</code> metadata, comma separated. Without them, the default ACL
	 * <code>&lt;service bean name&gt;_&lt;eventId&gt;</code> when it is required, else none.
	 */
	private List<String> authorities(ChenileServiceDefinition serviceDefinition, String eventId) {
		EventInformation eventInformation = stmActionsInfoProvider.getEventInformation(eventId);
		Object acls = eventInformation == null || eventInformation.getMetadata() == null
				? null : eventInformation.getMetadata().get("acls");
		if (acls != null && !acls.toString().isBlank()) {
			return Arrays.stream(acls.toString().split(",")).map(String::trim).filter(acl -> !acl.isEmpty()).toList();
		}
		if (!defaultAclRequired || serviceDefinition == null) return List.of();
		return List.of((serviceDefinition.getName() + "_" + eventId).toLowerCase());
	}

	public Map<String, EventData> getConfigs() {
		if (configs == null) {
			storeBodyTypeSelector();
		}
		return configs;
	}
}
