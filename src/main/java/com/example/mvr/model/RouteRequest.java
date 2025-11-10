package com.example.mvr.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class RouteRequest {
	@JsonProperty("tenant_id")
	private String tenantId;

	@JsonProperty("service_url")
	private String serviceUrl;

	public String getTenantId() {
		return tenantId;
	}

	public void setTenantId(String tenantId) {
		this.tenantId = tenantId;
	}

	public String getServiceUrl() {
		return serviceUrl;
	}

	public void setServiceUrl(String serviceUrl) {
		this.serviceUrl = serviceUrl;
	}
}


