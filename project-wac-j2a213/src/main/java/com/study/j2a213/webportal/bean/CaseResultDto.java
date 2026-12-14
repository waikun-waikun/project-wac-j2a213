package com.study.j2a213.webportal.bean;

public class CaseResultDto {
    
    private Integer sort_order;
    private String output;
    private Boolean is_correct;

    // --- コンストラクタ ---
    public CaseResultDto() {
    }

    // --- getter / setter ---
    public Integer getSort_order() {
        return sort_order;
    }

    public void setSort_order(Integer sort_order) {
        this.sort_order = sort_order;
    }

    public String getOutput() {
        return output;
    }

    public void setOutput(String output) {
        this.output = output;
    }

    public Boolean getIs_correct() {
        return is_correct;
    }

    public void setIs_correct(Boolean is_correct) {
        this.is_correct = is_correct;
    }
}
