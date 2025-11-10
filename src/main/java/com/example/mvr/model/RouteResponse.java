package com.example.mvr.model;

public class RouteResponse {
	private String tenantId;
	private String version;
	private String targetService;

	public RouteResponse() { }

	public RouteResponse(String tenantId, String version, String targetService) {
		this.tenantId = tenantId;
		this.version = version;
		this.targetService = targetService;
	}

	public String getTenantId() {
		return tenantId;
	}

	public void setTenantId(String tenantId) {
		this.tenantId = tenantId;
	}

	public String getVersion() {
		return version;
	}

	public void setVersion(String version) {
		this.version = version;
	}

	public String getTargetService() {
		return targetService;
	}

	public void setTargetService(String targetService) {
		this.targetService = targetService;
	}
}


