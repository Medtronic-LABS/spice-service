package com.mdtlabs.coreplatform.spiceservice.common;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mdtlabs.coreplatform.common.Constants;

@ExtendWith(MockitoExtension.class)
public class RiskLevelAlorithmTest {
	
    @InjectMocks
    private RiskLevelAlgorithm riskLevelAlgorithm;

    @Test
    void getPhq9RiskLevel() {
       
        //then
        String riskLevel = riskLevelAlgorithm.calculatePhq9RiskLevel(21);
        Assertions.assertEquals(Constants.SEVERE, riskLevel);
    }
    
    @Test
    void getPhq9RiskLevelNegativeCase() {
       
        //then
        String riskLevel = riskLevelAlgorithm.calculatePhq9RiskLevel(0);
        Assertions.assertNull(riskLevel);
    }
    
    @Test
    void getGad7RiskLevel() {
       
        //then
        String riskLevel = riskLevelAlgorithm.calculateGad7RiskLevel(9);
        Assertions.assertEquals(Constants.SEVERE, riskLevel);
    }
}
