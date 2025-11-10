package com.example.mvr.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

@Service
public class PolicyService {
	private static final Logger log = LoggerFactory.getLogger(PolicyService.class);
	private static final String TENANT_VERSION_HASH = "tenant_versions";

	private final StringRedisTemplate stringRedisTemplate;
	private final ObjectMapper objectMapper;
	private final String latestAliasVersion;
	private final String clusterDomain;

	public PolicyService(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper,
	                    @Value("${app.version.latest:v1}") String latestAliasVersion,
	                    @Value("${app.clusterDomain:svc.cluster.local}") String clusterDomain) {
		this.stringRedisTemplate = stringRedisTemplate;
		this.objectMapper = objectMapper;
		this.latestAliasVersion = latestAliasVersion;
		this.clusterDomain = clusterDomain;
	}

	public void loadInitialPolicies() {
		try {
			ClassPathResource resource = new ClassPathResource("tenant-policies.json");
			Map<String, String> policies = objectMapper.readValue(
				resource.getInputStream(),
				new TypeReference<Map<String, String>>() {}
			);
			if (policies != null && !policies.isEmpty()) {
				HashOperations<String, String, String> ops = stringRedisTemplate.opsForHash();
				ops.putAll(TENANT_VERSION_HASH, policies);
				log.info("Loaded {} tenant policies into Redis", policies.size());
			} else {
				log.warn("No policies found in tenant-policies.json");
			}
		} catch (IOException e) {
			log.error("Failed to load tenant policies from JSON", e);
		}
	}

	public String getVersionForTenant(String tenantId) {
		HashOperations<String, String, String> ops = stringRedisTemplate.opsForHash();
		String version = ops.get(TENANT_VERSION_HASH, tenantId);
		if (version == null) {
			return "default";
		}
		if ("latest".equalsIgnoreCase(version)) {
			return latestAliasVersion;
		}
		return version;
	}

	public void updateTenantVersion(String tenant, String version) {
		HashOperations<String, String, String> ops = stringRedisTemplate.opsForHash();
		ops.put(TENANT_VERSION_HASH, tenant, version);
		log.info("Updated policy for tenant={} to version={}", tenant, version);
	}

	public String buildTargetServiceFqdn(String baseServiceName, String version) {
		return baseServiceName + "-" + version + "." + clusterDomain;
	}
}


