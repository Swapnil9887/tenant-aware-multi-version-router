package com.example.mvr.context;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;

public class RequestContextExtractor {
	public static final String HEADER_TENANT_ID = "X-Tenant-Id";
	public static final String QUERY_TENANT_ID = "tenant_id";

	public static String extractTenantId(HttpServletRequest request, String bodyTenantId) {
		String fromHeader = request.getHeader(HEADER_TENANT_ID);
		if (StringUtils.hasText(fromHeader)) {
			return fromHeader.trim();
		}
		String fromQuery = request.getParameter(QUERY_TENANT_ID);
		if (StringUtils.hasText(fromQuery)) {
			return fromQuery.trim();
		}
		if (StringUtils.hasText(bodyTenantId)) {
			return bodyTenantId.trim();
		}
		return null;
	}
}


