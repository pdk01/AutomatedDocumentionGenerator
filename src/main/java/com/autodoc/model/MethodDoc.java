package com.autodoc.model;

public class MethodDoc {
    private String className;
    private String methodName;
    private String signature;
    private String description;
    private String sourcePath;

    public MethodDoc() {
    }

    public MethodDoc(String className, String methodName, String signature, String description, String sourcePath) {
        this.className = className;
        this.methodName = methodName;
        this.signature = signature;
        this.description = description;
        this.sourcePath = sourcePath;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSourcePath() {
        return sourcePath;
    }

    public void setSourcePath(String sourcePath) {
        this.sourcePath = sourcePath;
    }
}
