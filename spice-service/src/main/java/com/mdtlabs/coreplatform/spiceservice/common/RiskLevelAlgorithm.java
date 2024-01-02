package com.mdtlabs.coreplatform.spiceservice.common;

import org.springframework.stereotype.Service;

import com.mdtlabs.coreplatform.common.Constants;

@Service
public class RiskLevelAlgorithm {
	
	public String calculatePhq9RiskLevel(int phq9RiskScore) {
		String phq9RiskLevel = null;
		if(phq9RiskScore >= 1 && phq9RiskScore <= 4) {
			phq9RiskLevel = Constants.MINIMAL;
		} else if(phq9RiskScore >= 5 && phq9RiskScore <= 9) {
			phq9RiskLevel = Constants.MILD;
		} else if(phq9RiskScore >= 10 && phq9RiskScore <= 14) {
			phq9RiskLevel = Constants.MODERATE;
		} else if(phq9RiskScore  >= 15 && phq9RiskScore <= 19) {
			phq9RiskLevel = Constants.MODERATELY_SEVERE;
		} else if(phq9RiskScore >= 20 && phq9RiskScore <= 27) {
			phq9RiskLevel = Constants.SEVERE;
		}
		return phq9RiskLevel;
	}
	
	public String calculateGad7RiskLevel(int gad7RiskScore) {
		String gad7RiskLevel;
		if(gad7RiskScore >= 0 && gad7RiskScore <= 2) {
			gad7RiskLevel = Constants.NORMAL;
		} else if(gad7RiskScore >= 3 && gad7RiskScore <= 5) {
			gad7RiskLevel = Constants.MILD;
		} else if(gad7RiskScore >= 6 && gad7RiskScore <= 8) {
			gad7RiskLevel = Constants.MODERATE;
		} else {
			gad7RiskLevel = Constants.SEVERE;
		}
		return gad7RiskLevel;
	}
}
