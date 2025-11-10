package com.example.mvr.config;

import com.example.mvr.service.PolicyService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class PolicyLoader implements ApplicationRunner {
	private final PolicyService policyService;

	public PolicyLoader(PolicyService policyService) {
		this.policyService = policyService;
	}

	@Override
	public void run(ApplicationArguments args) {
		policyService.loadInitialPolicies();
	}
}


