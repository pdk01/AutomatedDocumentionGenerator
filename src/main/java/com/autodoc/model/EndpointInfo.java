package com.autodoc.model;

public class EndpointInfo {
    private String httpMethod;
    private String path;
    private String controller;
    private String controllerFqn;
    private String method;
    private String methodSignature;
    private String description;
    private String sourcePath;
    private String consumes;
    private String produces;
    private String auth;
    private String validation;
    private String keyExceptions;

    public EndpointInfo() {
    }

    public EndpointInfo(String httpMethod, String path, String controller, String controllerFqn, String method,
                        String methodSignature, String description, String sourcePath, String consumes,
                        String produces, String auth, String validation, String keyExceptions) {
        this.httpMethod = httpMethod;
        this.path = path;
        this.controller = controller;
        this.controllerFqn = controllerFqn;
        this.method = method;
        this.methodSignature = methodSignature;
        this.description = description;
        this.sourcePath = sourcePath;
        this.consumes = consumes;
        this.produces = produces;
        this.auth = auth;
        this.validation = validation;
        this.keyExceptions = keyExceptions;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public void setHttpMethod(String httpMethod) {
        this.httpMethod = httpMethod;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getController() {
        return controller;
    }

    public void setController(String controller) {
        this.controller = controller;
    }

    public String getControllerFqn() {
        return controllerFqn;
    }

    public void setControllerFqn(String controllerFqn) {
        this.controllerFqn = controllerFqn;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getMethodSignature() {
        return methodSignature;
    }

    public void setMethodSignature(String methodSignature) {
        this.methodSignature = methodSignature;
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

    public String getConsumes() {
        return consumes;
    }

    public void setConsumes(String consumes) {
        this.consumes = consumes;
    }

    public String getProduces() {
        return produces;
    }

    public void setProduces(String produces) {
        this.produces = produces;
    }

    public String getAuth() {
        return auth;
    }

    public void setAuth(String auth) {
        this.auth = auth;
    }

    public String getValidation() {
        return validation;
    }

    public void setValidation(String validation) {
        this.validation = validation;
    }

    public String getKeyExceptions() {
        return keyExceptions;
    }

    public void setKeyExceptions(String keyExceptions) {
        this.keyExceptions = keyExceptions;
    }
}
