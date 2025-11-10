package com.example.mvr.controller;

import com.example.mvr.model.PolicyUpdateRequest;
import com.example.mvr.model.RouteRequest;
import com.example.mvr.model.RouteResponse;
import com.example.mvr.service.PolicyService;
import com.example.mvr.context.RequestContextExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.reactive.function.client.WebClient;
import jakarta.servlet.http.HttpServletRequest;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping(path = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
public class RouterController {
	private static final Logger log = LoggerFactory.getLogger(RouterController.class);

	private final PolicyService policyService;
	private final WebClient webClient;
	private final String defaultNamespace;
	private final ObjectMapper objectMapper;

	public RouterController(PolicyService policyService, WebClient.Builder webClientBuilder,
	                        @Value("${app.namespace:}") String defaultNamespace,
	                        ObjectMapper objectMapper) {
		this.policyService = policyService;
		this.webClient = webClientBuilder.build();
		this.defaultNamespace = defaultNamespace;
		this.objectMapper = objectMapper;
	}

	@PostMapping(path = "/route", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<String> route(@RequestBody RouteRequest request, HttpServletRequest httpServletRequest) throws Exception {
		String tenantId = RequestContextExtractor.extractTenantId(httpServletRequest, request.getTenantId());
		String serviceUrl = request.getServiceUrl();

		String version = policyService.getVersionForTenant(tenantId);
		String targetService = policyService.buildTargetServiceFqdn(serviceUrl, version);

		log.info("Routing decision: tenantId={}, serviceUrl={}, version={}, targetService={}",
			tenantId, serviceUrl, version, targetService);

		RouteResponse response = new RouteResponse(tenantId, version, targetService);
		return ResponseEntity.ok(objectMapper.writeValueAsString(response));
	}

	@PostMapping(path = "/policy/update", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Void> updatePolicy(@RequestBody PolicyUpdateRequest request) {
		policyService.updateTenantVersion(request.getTenant(), request.getVersion());
		return ResponseEntity.noContent().build();
	}

	@GetMapping(path = "/route", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<String> routeQuery(@RequestParam(name = "tenant_id", required = false) String tenantId,
	                                                @RequestParam(name = "service_url") String serviceUrl,
	                                                HttpServletRequest httpServletRequest) throws Exception {
		String resolvedTenant = RequestContextExtractor.extractTenantId(httpServletRequest, tenantId);
		String version = policyService.getVersionForTenant(resolvedTenant);
		String targetService = policyService.buildTargetServiceFqdn(serviceUrl, version);
		log.info("Routing decision: tenantId={}, serviceUrl={}, version={}, targetService={}",
			resolvedTenant, serviceUrl, version, targetService);
		return ResponseEntity.ok(objectMapper.writeValueAsString(new RouteResponse(resolvedTenant, version, targetService)));
	}

	@GetMapping(path = "/proxy/**", produces = MediaType.APPLICATION_JSON_VALUE)
	public Object proxy(ServerWebExchange exchange,
	                    @RequestParam(name = "tenant_id", required = false) String tenantId,
	                    @RequestParam(name = "service_url") String serviceUrl) {
		String path = exchange.getRequest().getPath().pathWithinApplication().value().replaceFirst("^/api/proxy", "");
		String version = policyService.getVersionForTenant(tenantId);
		String host = policyService.buildTargetServiceFqdn(serviceUrl, version);
		String url = "http://" + host + path;
		log.info("Proxying request: tenantId={}, to={}", tenantId, url);
		return webClient
			.method(exchange.getRequest().getMethod())
			.uri(url)
			.headers(h -> exchange.getRequest().getHeaders().forEach((k, v) -> h.put(k, v)))
			.retrieve()
			.bodyToMono(String.class);
	}
}


