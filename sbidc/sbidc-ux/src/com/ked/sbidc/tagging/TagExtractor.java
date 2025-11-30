package com.ked.sbidc.tagging;

import java.util.*;
import java.util.logging.Logger;
import javax.baja.data.BIDataValue;
import javax.baja.sys.*;
import javax.baja.naming.*;
import javax.baja.control.*;
import javax.baja.tag.*;
import javax.baja.util.*;
import javax.baja.query.*;

public class TagExtractor {
    private static final Logger logger = Logger.getLogger(TagExtractor.class.getName());

    /**
     * Find points using proper NEQL syntax
     */
    public List<PointData> findPointsByTags(Map<String, String> tagFilters) {
        List<PointData> points = new ArrayList<>();

        try {
            logger.info("Finding points with tags: " + tagFilters);

            // Build proper NEQL query
            String neqlQuery = buildNeqlQuery(tagFilters);
            logger.info("NEQL Query: " + neqlQuery);

            // Create and execute query
            BOrd queryOrd = BOrd.make(neqlQuery);
            BQueryResult result = (BQueryResult) queryOrd.get();

            // Process results
            result.stream().forEach(entity -> {
                PointData pointData = getPointData(entity);
                if (pointData != null) {
                    points.add(pointData);
                }
            });

            logger.info("Found " + points.size() + " points");

        } catch (Exception e) {
            logger.severe("Error in NEQL query: " + e.getMessage());
        }

        return points;
    }

    /**
     * Build proper NEQL query based on Summit presentation examples
     */
    private String buildNeqlQuery(Map<String, String> tagFilters) {
        if (tagFilters.isEmpty()) {
            return "neql:point:type"; // Find all points
        }

        StringBuilder query = new StringBuilder("neql:");
        List<String> conditions = new ArrayList<>();

        for (Map.Entry<String, String> entry : tagFilters.entrySet()) {
            String tagName = entry.getKey();
            String tagValue = entry.getValue();

            // Proper NEQL syntax: tagName = "value"
            String condition = tagName + " = \"" + tagValue + "\"";
            conditions.add(condition);
        }

        if (conditions.size() == 1) {
            query.append(conditions.get(0));
        } else {
            query.append(String.join(" and ", conditions));
        }

        return query.toString();
    }

    /**
     * Get point data from Entity
     */
    private PointData getPointData(Entity entity) {
        try {
            // Get the component from entity
            Optional<BOrd> ordOpt = entity.getOrdToEntity();
            if (!ordOpt.isPresent()) {
                return null;
            }

            BOrd pointOrd = ordOpt.get();
            BComponent component = (BComponent) pointOrd.get();

            if (component instanceof BControlPoint) {
                BControlPoint point = (BControlPoint) component;

                // Get current value
                String currentValue = getPointValue(point);

                // Get tags from entity
                Map<String, String> tags = getTagsFromEntity(entity);

                return new PointData(
                        pointOrd.toString(),
                        currentValue,
                        tags,
                        point.getSlotPath().toString()
                );
            }
        } catch (Exception e) {
            logger.warning("Error getting point data from entity: " + e.getMessage());
        }
        return null;
    }

    /**
     * Get tags from Entity using proper Tag API
     */
    private Map<String, String> getTagsFromEntity(Entity entity) {
        Map<String, String> tags = new HashMap<>();

        try {
            // Get all tags from entity
            Tags entityTags = entity.tags();
            Collection<Tag> allTags = entityTags.getAll();

            for (Tag tag : allTags) {
                if (tag != null) {
                    String tagName = tag.getId().getName();
                    BIDataValue tagValue = tag.getValue();
                    if (tagName != null && tagValue != null) {
                        tags.put(tagName, tagValue.toString());
                    }
                }
            }

            // Add entity info
            entity.getOrdToEntity().ifPresent(ord -> {
                tags.put("entityOrd", ord.toString());
            });

        } catch (Exception e) {
            logger.warning("Error getting tags from entity: " + e.getMessage());
        }

        return tags;
    }

    private String getPointValue(BControlPoint point) {
        try {
            BValue value = point.getOutStatusValue();
            return value != null ? value.toString() : "N/A";
        } catch (Exception e) {
            return "Error";
        }
    }

    /**
     * Find all points with specific tag patterns
     */
    public List<PointData> findPointsByTagPattern(String tagPattern, String valuePattern) {
        List<PointData> points = new ArrayList<>();

        try {
            // Use NEQL with pattern matching
            String query = "neql:" + tagPattern + " like \".*" + valuePattern + ".*\"";
            logger.info("Pattern query: " + query);

            BOrd queryOrd = BOrd.make(query);
            BQueryResult result = (BQueryResult) queryOrd.get();

            result.stream().forEach(entity -> {
                PointData pointData = getPointData(entity);
                if (pointData != null) {
                    points.add(pointData);
                }
            });

        } catch (Exception e) {
            logger.severe("Error in pattern query: " + e.getMessage());
        }

        return points;
    }

    /**
     * Extract tags from point name (fallback method for existing servlet code)
     */
    public Map<String, String> extractTags(String pointName) {
        Map<String, String> tags = new HashMap<>();

        try {
            logger.info("Extracting tags from point name: " + pointName);

            // Simple name parsing as fallback
            if (pointName.contains("_")) {
                String[] parts = pointName.split("_");
                if (parts.length >= 2) {
                    tags.put("rack", parts[0]);
                    tags.put("sensorType", parts[1]);
                    if (parts.length >= 3) {
                        tags.put("position", parts[2]);
                    }
                }
            }

            // Add data type based on point name patterns
            if (pointName.toLowerCase().contains("temp")) {
                tags.put("dataType", "temperature");
                tags.put("unit", "°C");
            } else if (pointName.toLowerCase().contains("power")) {
                tags.put("dataType", "power");
                tags.put("unit", "kW");
            } else if (pointName.toLowerCase().contains("humidity")) {
                tags.put("dataType", "humidity");
                tags.put("unit", "%");
            } else {
                tags.put("dataType", "unknown");
            }

            logger.info("Extracted tags: " + tags);

        } catch (Exception e) {
            logger.warning("Error extracting tags from point name: " + e.getMessage());
        }

        return tags;
    }

    /**
     * Get all possible tag keys
     */
    public Set<String> getAllTagKeys() {
        return new HashSet<>(Arrays.asList(
                "point:type", "point:floor", "point:serverHall", "point:rackId",
                "point:tempLevel", "dataType", "unit", "rack", "sensorType",
                "position", "componentName", "slotPath", "entityOrd"
        ));
    }

    /**
     * Simple data class
     */
    public static class PointData {
        public String pointOrd;
        public String currentValue;
        public Map<String, String> tags;
        public String slotPath;
        public Date timestamp;

        public PointData(String pointOrd, String currentValue,
                         Map<String, String> tags, String slotPath) {
            this.pointOrd = pointOrd;
            this.currentValue = currentValue;
            this.tags = tags != null ? new HashMap<>(tags) : new HashMap<>();
            this.slotPath = slotPath;
            this.timestamp = new Date();
        }
    }
}