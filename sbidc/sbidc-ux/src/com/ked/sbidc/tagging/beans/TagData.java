package com.ked.sbidc.tagging.beans;

import java.time.Instant;
import java.util.Map;
import java.util.HashMap;

public class TagData {
    private String pointName;
    private Double value;
    private Map<String, String> tags;
    private Instant timestamp;
    private String dataType;

    public TagData(String pointName, Double value, Map<String, String> tags) {
        this.pointName = pointName;
        this.value = value;
        this.tags = tags != null ? new HashMap<>(tags) : new HashMap<>();
        this.timestamp = Instant.now();
        this.dataType = tags != null ? tags.get("dataType") : "unknown";

        // Ensure dataType is set
        if (this.dataType == null || this.dataType.isEmpty()) {
            this.dataType = "unknown";
        }
    }

    // Getters and setters
    public String getPointName() { return pointName; }
    public void setPointName(String pointName) { this.pointName = pointName; }

    public Double getValue() { return value; }
    public void setValue(Double value) { this.value = value; }

    public Map<String, String> getTags() { return new HashMap<>(tags); }
    public void setTags(Map<String, String> tags) { this.tags = new HashMap<>(tags); }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public String getTagValue(String tagKey) {
        return tags.get(tagKey);
    }

    @Override
    public String toString() {
        return "TagData{" +
                "pointName='" + pointName + '\'' +
                ", value=" + value +
                ", tags=" + tags +
                ", timestamp=" + timestamp +
                ", dataType='" + dataType + '\'' +
                '}';
    }
}