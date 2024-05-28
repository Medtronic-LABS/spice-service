package com.mdtlabs.coreplatform.spiceservice.common.dto;

import lombok.Data;

@Data
public class APGARScoreDTO {

    private int activity;

    private int pulse;

    private int grimace;

    private int appearance;

    private int respiration;

    private int oneMinuteTotalScore;

    private int fiveMinuteTotalScore;

    private int tenMinuteTotalScore;

}
