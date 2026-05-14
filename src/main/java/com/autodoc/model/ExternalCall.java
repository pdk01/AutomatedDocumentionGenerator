package com.autodoc.model;

public class ExternalCall {
    private String type;
    private String target;
    private String sourceMethod;

    public ExternalCall() {
    }

    public ExternalCall(String type, String target, String sourceMethod) {
        this.type = type;
        this.target = target;
        this.sourceMethod = sourceMethod;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public String getSourceMethod() {
        return sourceMethod;
    }

    public void setSourceMethod(String sourceMethod) {
        this.sourceMethod = sourceMethod;
    }
}
