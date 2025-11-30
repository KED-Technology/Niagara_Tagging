package com.ked.sbidc.tagging;

import com.tridium.json.JSONObject;
import com.tridium.json.JSONArray;
import com.tridium.json.JSONException;
import com.ked.sbidc.tagging.beans.TagData;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.time.Instant;
import java.util.logging.Logger;

/**
 * Servlet for handling tag data operations - save and retrieve
 * Designed to handle 5000+ racks with multiple points
 */
public class TagDataServlet extends HttpServlet {
    private TagExtractor tagExtractor;
    private ConcurrentHashMap<String, TagData> dataStore;
    private ExecutorService executorService;
    private static final Logger logger = Logger.getLogger(TagDataServlet.class.getName());

    // Configuration
    private static final int MAX_CONCURRENT_REQUESTS = 100;
    private static final int DATA_RETENTION_HOURS = 24;

    @Override
    public void init() throws ServletException {
        logger.info("=== TagDataServlet INITIALIZING ===");
        logger.info("Servlet Name: " + getServletName());
        logger.info("Servlet Context: " + getServletContext().getContextPath());

        this.tagExtractor = new TagExtractor();
        this.dataStore = new ConcurrentHashMap<>();
        this.executorService = Executors.newFixedThreadPool(MAX_CONCURRENT_REQUESTS);

        // Start cleanup scheduler
        startCleanupScheduler();

        logger.info("=== TagDataServlet INITIALIZED SUCCESSFULLY ===");
        logger.info("Servlet will handle: /api/tagdata/*");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        PrintWriter out = response.getWriter();
        JSONObject result = new JSONObject();

        try {
            String requestBody = getRequestBody(request);
            JSONObject requestData = new JSONObject(requestBody);

            String action = requestData.optString("action");

            if ("save".equals(action)) {
                handleSaveData(requestData, result);
            } else if ("batchSave".equals(action)) {
                handleBatchSave(requestData, result);
            } else {
                result.put("success", false);
                result.put("error", "Unknown action: " + action);
            }

        } catch (Exception e) {
            logger.severe("Error processing POST request: " + e.getMessage());
            try {
                result.put("success", false);
                result.put("error", e.getMessage());
            } catch (JSONException je) {
                // Fallback error response
                out.print("{\"success\":false,\"error\":\"Internal server error\"}");
                out.flush();
                return;
            }
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }

        out.print(result.toString());
        out.flush();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        PrintWriter out = response.getWriter();
        JSONObject result = new JSONObject();

        try {
            String action = request.getParameter("action");

            if ("getData".equals(action)) {
                handleGetData(request, result);
            } else if ("getByTags".equals(action)) {
                handleGetByTags(request, result);
            } else if ("getDashboardData".equals(action)) {
                handleGetDashboardData(request, result);
            } else if ("health".equals(action)) {
                handleHealthCheck(result);
            } else if ("findPoints".equals(action)) {
                handleFindPoints(request, result);
            } else if ("findTemperaturePoints".equals(action)) {
                handleFindTemperaturePoints(request, result);
            } else if ("findPointsByPattern".equals(action)) {
                handleFindPointsByPattern(request, result);
            } else {
                result.put("success", false);
                result.put("error", "Unknown action: " + action);
            }

        } catch (Exception e) {
            logger.severe("Error processing GET request: " + e.getMessage());
            try {
                result.put("success", false);
                result.put("error", e.getMessage());
            } catch (JSONException je) {
                // Fallback error response
                out.print("{\"success\":false,\"error\":\"Internal server error\"}");
                out.flush();
                return;
            }
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }

        out.print(result.toString());
        out.flush();
    }

    // ========== NEW NEQL-BASED METHODS ==========

    /**
     * Handle finding points using NEQL queries
     */
    private void handleFindPoints(HttpServletRequest request, JSONObject result) throws JSONException {
        try {
            Map<String, String> filters = new HashMap<>();

            // Get filter parameters - using proper tag names from your screenshot
            String pointType = request.getParameter("point:type");
            String pointFloor = request.getParameter("point:floor");
            String pointServerHall = request.getParameter("point:serverHall");
            String pointRackId = request.getParameter("point:rackId");
            String pointTempLevel = request.getParameter("point:tempLevel");

            // Use exact tag names from your screenshot
            if (pointType != null) filters.put("point:type", pointType);
            if (pointFloor != null) filters.put("point:floor", pointFloor);
            if (pointServerHall != null) filters.put("point:serverHall", pointServerHall);
            if (pointRackId != null) filters.put("point:rackId", pointRackId);
            if (pointTempLevel != null) filters.put("point:tempLevel", pointTempLevel);

            List<TagExtractor.PointData> points = tagExtractor.findPointsByTags(filters);

            // Convert to JSON
            JSONArray pointsArray = convertPointDataToJsonArray(points);

            result.put("success", true);
            result.put("points", pointsArray);
            result.put("count", pointsArray.length());

            // Add query info
            JSONObject queryInfo = new JSONObject();
            queryInfo.put("filters", filters);
            result.put("query", queryInfo);

            logger.info("NEQL query completed: found " + pointsArray.length() + " points");

        } catch (Exception e) {
            logger.severe("Error in handleFindPoints: " + e.getMessage());
            result.put("success", false);
            result.put("error", e.getMessage());
        }
    }

    /**
     * Direct query for temperature points
     */
    private void handleFindTemperaturePoints(HttpServletRequest request, JSONObject result) throws JSONException {
        try {
            Map<String, String> filters = new HashMap<>();
            filters.put("point:type", "temperature");

            List<TagExtractor.PointData> points = tagExtractor.findPointsByTags(filters);
            JSONArray pointsArray = convertPointDataToJsonArray(points);

            result.put("success", true);
            result.put("points", pointsArray);
            result.put("count", pointsArray.length());
            result.put("message", "Found " + pointsArray.length() + " temperature points");

        } catch (Exception e) {
            logger.severe("Error in handleFindTemperaturePoints: " + e.getMessage());
            result.put("success", false);
            result.put("error", e.getMessage());
        }
    }

    /**
     * Handle pattern-based searches
     */
    private void handleFindPointsByPattern(HttpServletRequest request, JSONObject result) throws JSONException {
        try {
            String tagPattern = request.getParameter("tagPattern");
            String valuePattern = request.getParameter("valuePattern");

            if (tagPattern == null || valuePattern == null) {
                result.put("success", false);
                result.put("error", "Missing required parameters: tagPattern and valuePattern");
                return;
            }

            List<TagExtractor.PointData> points = tagExtractor.findPointsByTagPattern(tagPattern, valuePattern);
            JSONArray pointsArray = convertPointDataToJsonArray(points);

            result.put("success", true);
            result.put("points", pointsArray);
            result.put("count", pointsArray.length());
            result.put("pattern", tagPattern + " like .*" + valuePattern + ".*");

        } catch (Exception e) {
            logger.severe("Error in handleFindPointsByPattern: " + e.getMessage());
            result.put("success", false);
            result.put("error", e.getMessage());
        }
    }

    /**
     * Convert PointData list to JSON array
     */
    private JSONArray convertPointDataToJsonArray(List<TagExtractor.PointData> points) throws JSONException {
        JSONArray array = new JSONArray();
        for (TagExtractor.PointData point : points) {
            array.put(convertPointDataToJson(point));
        }
        return array;
    }

    /**
     * Convert single PointData to JSON
     */
    private JSONObject convertPointDataToJson(TagExtractor.PointData point) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("pointOrd", point.pointOrd);
        json.put("currentValue", point.currentValue);
        json.put("slotPath", point.slotPath);
        json.put("timestamp", point.timestamp.toString());

        JSONObject tagsJson = new JSONObject();
        for (Map.Entry<String, String> tag : point.tags.entrySet()) {
            tagsJson.put(tag.getKey(), tag.getValue());
        }
        json.put("tags", tagsJson);

        return json;
    }

    // ========== EXISTING METHODS (UPDATED) ==========

    private void handleSaveData(JSONObject requestData, JSONObject result) throws JSONException {
        String pointName = requestData.optString("pointName");
        double value = requestData.optDouble("value");

        if (pointName == null || pointName.isEmpty() || Double.isNaN(value)) {
            result.put("success", false);
            result.put("error", "Missing required fields: pointName and value");
            return;
        }

        // Extract tags from point name
        Map<String, String> tags = tagExtractor.extractTags(pointName);

        // Create and store data
        TagData tagData = new TagData(pointName, value, tags);
        dataStore.put(pointName, tagData);

        logger.info("Saved data for point: " + pointName + " with value: " + value);

        result.put("success", true);
        result.put("message", "Data saved successfully");
        result.put("pointName", pointName);

        // Convert tags map to JSONObject
        JSONObject tagsJson = new JSONObject();
        for (Map.Entry<String, String> entry : tags.entrySet()) {
            tagsJson.put(entry.getKey(), entry.getValue());
        }
        result.put("tags", tagsJson);
    }

    private void handleBatchSave(JSONObject requestData, JSONObject result) throws JSONException {
        JSONArray points = requestData.optJSONArray("points");

        if (points == null || points.length() == 0) {
            result.put("success", false);
            result.put("error", "No points provided for batch save");
            return;
        }

        int successCount = 0;
        JSONArray savedPoints = new JSONArray();

        for (int i = 0; i < points.length(); i++) {
            try {
                JSONObject point = points.getJSONObject(i);
                String pointName = point.optString("pointName");
                double value = point.optDouble("value");

                if (pointName != null && !pointName.isEmpty() && !Double.isNaN(value)) {
                    Map<String, String> tags = tagExtractor.extractTags(pointName);
                    TagData tagData = new TagData(pointName, value, tags);
                    dataStore.put(pointName, tagData);

                    successCount++;

                    JSONObject savedPoint = new JSONObject();
                    savedPoint.put("pointName", pointName);

                    JSONObject pointTags = new JSONObject();
                    for (Map.Entry<String, String> entry : tags.entrySet()) {
                        pointTags.put(entry.getKey(), entry.getValue());
                    }
                    savedPoint.put("tags", pointTags);

                    savedPoints.put(savedPoint);
                }
            } catch (Exception e) {
                logger.warning("Error processing point in batch: " + e.getMessage());
            }
        }

        logger.info("Batch save completed: " + successCount + " out of " + points.length() + " points saved");

        result.put("success", true);
        result.put("message", "Saved " + successCount + " out of " + points.length() + " points");
        result.put("savedPoints", savedPoints);
        result.put("successCount", successCount);
        result.put("totalCount", points.length());
    }

    private void handleGetData(HttpServletRequest request, JSONObject result) throws JSONException {
        String pointName = request.getParameter("pointName");

        if (pointName != null) {
            // Get specific point
            TagData data = dataStore.get(pointName);
            if (data != null) {
                result.put("success", true);
                result.put("data", convertTagDataToJson(data));
                logger.fine("Retrieved data for point: " + pointName);
            } else {
                result.put("success", false);
                result.put("error", "Point not found: " + pointName);
                logger.warning("Point not found: " + pointName);
            }
        } else {
            // Get all data (with pagination for large datasets)
            int limit = getIntParameter(request, "limit", 1000);
            int offset = getIntParameter(request, "offset", 0);

            List<TagData> allData = new ArrayList<>(dataStore.values());

            // Apply pagination
            int endIndex = Math.min(offset + limit, allData.size());
            List<TagData> paginatedData = allData.subList(offset, endIndex);

            JSONArray dataArray = new JSONArray();
            for (TagData data : paginatedData) {
                dataArray.put(convertTagDataToJson(data));
            }

            result.put("success", true);
            result.put("data", dataArray);
            result.put("total", allData.size());
            result.put("offset", offset);
            result.put("limit", limit);
            result.put("returned", dataArray.length());

            logger.fine("Retrieved " + paginatedData.size() + " data points (total: " + allData.size() + ")");
        }
    }

    private void handleGetByTags(HttpServletRequest request, JSONObject result) throws JSONException {
        Map<String, String> filterTags = new HashMap<>();

        // Extract filter parameters
        for (String tagKey : tagExtractor.getAllTagKeys()) {
            String value = request.getParameter(tagKey);
            if (value != null && !value.trim().isEmpty()) {
                filterTags.put(tagKey, value);
            }
        }

        JSONArray filteredData = new JSONArray();

        for (TagData data : dataStore.values()) {
            if (matchesFilter(data, filterTags)) {
                filteredData.put(convertTagDataToJson(data));
            }
        }

        logger.fine("Filtered data with tags " + filterTags + ": found " + filteredData.length() + " matches");

        result.put("success", true);
        result.put("data", filteredData);

        JSONObject filtersJson = new JSONObject();
        for (Map.Entry<String, String> entry : filterTags.entrySet()) {
            filtersJson.put(entry.getKey(), entry.getValue());
        }
        result.put("filters", filtersJson);
        result.put("count", filteredData.length());
    }

    private void handleGetDashboardData(HttpServletRequest request, JSONObject result) throws JSONException {
        // Aggregate data for dashboard display
        JSONObject dashboardData = new JSONObject();

        // Count by data type
        Map<String, Integer> typeCounts = new HashMap<>();
        Map<String, Double> typeAverages = new HashMap<>();
        Map<String, Double> typeSums = new HashMap<>();
        Map<String, Integer> typeCountValues = new HashMap<>();

        for (TagData data : dataStore.values()) {
            String dataType = data.getDataType();
            if (dataType != null) {
                typeCounts.merge(dataType, 1, Integer::sum);

                if (data.getValue() != null) {
                    typeAverages.merge(dataType, data.getValue(), Double::sum);
                    typeSums.merge(dataType, data.getValue(), Double::sum);
                    typeCountValues.merge(dataType, 1, Integer::sum);
                }
            }
        }

        // Calculate averages
        JSONObject typeAveragesJson = new JSONObject();
        JSONObject typeSumsJson = new JSONObject();
        JSONObject typeCountsJson = new JSONObject();

        for (String type : typeAverages.keySet()) {
            int count = typeCountValues.get(type);
            if (count > 0) {
                typeAveragesJson.put(type, typeAverages.get(type) / count);
            }
            typeSumsJson.put(type, typeSums.get(type));
            typeCountsJson.put(type, typeCounts.get(type));
        }

        dashboardData.put("typeCounts", typeCountsJson);
        dashboardData.put("typeAverages", typeAveragesJson);
        dashboardData.put("typeSums", typeSumsJson);
        dashboardData.put("totalPoints", dataStore.size());

        // Recent data (last 100 points)
        JSONArray recentData = new JSONArray();
        dataStore.values().stream()
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .limit(100)
                .forEach(data -> {
                    try {
                        recentData.put(convertTagDataToJson(data));
                    } catch (JSONException e) {
                        logger.warning("Error converting recent data to JSON: " + e.getMessage());
                    }
                });

        dashboardData.put("recentData", recentData);

        // Statistics
        dashboardData.put("dataStoreSize", dataStore.size());
        dashboardData.put("lastUpdated", Instant.now().toString());

        logger.fine("Dashboard data generated: " + dataStore.size() + " total points");

        result.put("success", true);
        result.put("dashboardData", dashboardData);
    }

    private void handleHealthCheck(JSONObject result) throws JSONException {
        result.put("success", true);
        result.put("status", "healthy");
        result.put("service", "TagDataServlet");
        result.put("dataStoreSize", dataStore.size());
        result.put("timestamp", Instant.now().toString());
        result.put("version", "1.0.0");
    }

    private JSONObject convertTagDataToJson(TagData data) throws JSONException {
        JSONObject json = new JSONObject();
        json.put("pointName", data.getPointName());
        json.put("value", data.getValue());
        json.put("timestamp", data.getTimestamp().toString());
        json.put("dataType", data.getDataType());

        JSONObject tagsJson = new JSONObject();
        Map<String, String> tags = data.getTags();
        if (tags != null) {
            for (Map.Entry<String, String> entry : tags.entrySet()) {
                tagsJson.put(entry.getKey(), entry.getValue());
            }
        }
        json.put("tags", tagsJson);

        return json;
    }

    private boolean matchesFilter(TagData data, Map<String, String> filterTags) {
        for (Map.Entry<String, String> filter : filterTags.entrySet()) {
            String tagValue = data.getTagValue(filter.getKey());
            if (tagValue == null || !tagValue.equals(filter.getValue())) {
                return false;
            }
        }
        return true;
    }

    private String getRequestBody(HttpServletRequest request) throws IOException {
        StringBuilder buffer = new StringBuilder();
        BufferedReader reader = request.getReader();
        String line;
        while ((line = reader.readLine()) != null) {
            buffer.append(line);
        }
        return buffer.toString();
    }

    private int getIntParameter(HttpServletRequest request, String paramName, int defaultValue) {
        String value = request.getParameter(paramName);
        if (value != null) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                logger.warning("Invalid integer parameter " + paramName + ": " + value);
            }
        }
        return defaultValue;
    }

    private void startCleanupScheduler() {
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(this::cleanupOldData, 1, 1, TimeUnit.HOURS);
        logger.info("Cleanup scheduler started - will run every hour");
    }

    private void cleanupOldData() {
        try {
            Instant cutoff = Instant.now().minusSeconds(DATA_RETENTION_HOURS * 3600);
            int initialSize = dataStore.size();

            dataStore.entrySet().removeIf(entry ->
                    entry.getValue().getTimestamp().isBefore(cutoff));

            int finalSize = dataStore.size();
            int removedCount = initialSize - finalSize;

            if (removedCount > 0) {
                logger.info("Cleanup completed: " + removedCount + " entries removed, " + finalSize + " remaining");
            }
        } catch (Exception e) {
            logger.severe("Error during cleanup: " + e.getMessage());
        }
    }

    @Override
    public void destroy() {
        logger.info("=== TagDataServlet DESTROYING ===");

        if (executorService != null) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                    logger.info("Executor service forcefully shutdown");
                } else {
                    logger.info("Executor service shutdown gracefully");
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
                logger.warning("Executor service shutdown interrupted");
            }
        }

        dataStore.clear();
        logger.info("Data store cleared");
        logger.info("=== TagDataServlet DESTROYED ===");
    }
}