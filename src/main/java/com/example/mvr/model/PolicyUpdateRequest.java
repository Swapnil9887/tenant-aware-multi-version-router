package com.example.mvr.model;

public class PolicyUpdateRequest {
	private String tenant;
	private String version;

	public String getTenant() {
		return tenant;
	}

	public void setTenant(String tenant) {
		this.tenant = tenant;
	}

	public String getVersion() {
		return version;
	}

	public void setVersion(String version) {
		this.version = version;
	}
}


