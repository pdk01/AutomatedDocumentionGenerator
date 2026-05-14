package com.autodoc.model;

public class DiagramBundle {
    private String mermaid;
    private String plantUml;

    public DiagramBundle() {
    }

    public DiagramBundle(String mermaid, String plantUml) {
        this.mermaid = mermaid;
        this.plantUml = plantUml;
    }

    public String getMermaid() {
        return mermaid;
    }

    public void setMermaid(String mermaid) {
        this.mermaid = mermaid;
    }

    public String getPlantUml() {
        return plantUml;
    }

    public void setPlantUml(String plantUml) {
        this.plantUml = plantUml;
    }
}
