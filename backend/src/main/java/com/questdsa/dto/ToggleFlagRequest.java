package com.questdsa.dto;

public class ToggleFlagRequest {

    private Boolean flag;

    public ToggleFlagRequest() {}

    public ToggleFlagRequest(Boolean flag) {
        this.flag = flag;
    }

    public Boolean getFlag() { return flag; }
    public void setFlag(Boolean flag) { this.flag = flag; }
}
