package com.ked.sbidc.tagging;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

import javax.baja.driver.point.*;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import javax.baja.sys.BComponent;
import javax.baja.sys.Sys;
import javax.baja.naming.BOrd;
import javax.baja.control.BControlPoint;

import javax.baja.driver.BDevice;
import javax.baja.driver.BDeviceNetwork;
import javax.baja.driver.point.BPointFolder;
import javax.baja.tag.Entity;
import javax.baja.tag.Tag;
import javax.baja.tag.Tags;
import javax.baja.data.BIDataValue;

/**
 * Servlet to list all points and tags under ModbusTcpNetwork dynamically
 */
public class NiagaraRobustPointsTagsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    public static class Row {
        public final String network;
        public final String device;
        public final String folder;
        public final String pointOrd;
        public final String pointName;
        public final String value;
        public final String tagId;
        public final String tagValue;

        public Row(String network, String device, String folder,
                   String pointOrd, String pointName, String value,
                   String tagId, String tagValue) {
            this.network = network;
            this.device = device;
            this.folder = folder;
            this.pointOrd = pointOrd;
            this.pointName = pointName;
            this.value = value;
            this.tagId = tagId;
            this.tagValue = tagValue;
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("text/html; charset=UTF-8");
        PrintWriter out = resp.getWriter();

        out.println("<html><head><meta charset='utf-8'><title>Modbus Points & Tags</title>");
        out.println("<style>table{border-collapse:collapse;width:100%}td,th{border:1px solid #ccc;padding:6px;text-align:left}</style>");
        out.println("</head><body>");
        out.println("<h2>Points under station:|slot:/Drivers/ModbusTcpNetwork</h2>");

        List<Row> rows = new ArrayList<>();

        try {
            BOrd ord = BOrd.make("station:|slot:/Drivers/ModbusTcpNetwork");
            BComponent networkRoot = ord.resolve(Sys.getStation()).getComponent();

            if (networkRoot == null) {
                out.println("<p><strong>Could not resolve ModbusTcpNetwork ORD.</strong></p>");
                System.out.println("DEBUG: Network root is null!");
            } else if (networkRoot instanceof BDeviceNetwork) {
                BDeviceNetwork network = (BDeviceNetwork) networkRoot;
                System.out.println("DEBUG: Network root found: " + safeName(network));

                // Iterate all devices
                for (BDevice device : network.getDevices()) {
                    System.out.println("DEBUG: Device found: " + safeName(device));
                    traverseDevice(device, safeName(network), rows);
                }

            } else {
                System.out.println("DEBUG: Network root is NOT a BDeviceNetwork: " + networkRoot.getClass().getName());
            }
        } catch (Exception e) {
            out.printf("<p><strong>Error resolving base ORD:</strong> %s</p>", escapeHtml(e.toString()));
            e.printStackTrace();
        }

        // Render table
        out.println("<table>");
        out.println("<thead><tr><th>Network</th><th>Device</th><th>Folder</th><th>Point ORD</th><th>Point Name</th><th>Value</th><th>Tag ID</th></tr></thead>");
        out.println("<tbody>");
        for (Row r : rows) {
            out.printf("<tr><td>%s</td><td>%s</td><td>%s</td><td>%s</td><td>%s</td><td>%s</td><td>%s</td></tr>",
                    escapeHtml(r.network), escapeHtml(r.device), escapeHtml(r.folder),
                    escapeHtml(r.pointOrd), escapeHtml(r.pointName), escapeHtml(r.value),
                    r.tagId, r.tagValue); // here tagId contains the dropdown HTML
        }
        out.println("</tbody></table>");
        out.println("<p>Total rows: " + rows.size() + "</p>");
        out.println("</body></html>");
    }

//    private void traverseDevice(BDevice device, String networkName, List<Row> rows) {
//        System.out.println("DEBUG: Device found: " + safeName(device));
//
//        for (BComponent child : device.getChildComponents()) {
//            // Check if child is a point device ext (ModbusClientPointDeviceExt)
//            if (child instanceof BPointDeviceExt) {
//                BPointDeviceExt pointDevice = (BPointDeviceExt) child;
//                String folderName = safeName(pointDevice);
//                System.out.println("DEBUG: PointDeviceExt found: " + folderName);
//
//                BControlPoint[] points = pointDevice.getPoints(); // get all points inside
//                for (BControlPoint pt : points) {
//                    String ord = safeNavOrd(pt);
//                    String name = safeName(pt);
//                    String value = safeReadPointValue(pt);
//
//                    // Read tags if any
//                    String tagId = "";
//                    String tagValue = "";
//                    if (pt instanceof Entity) {
//                        Tags tags = ((Entity) pt).tags();
//                        if (!tags.isEmpty()) {
//                            Tag t = tags.iterator().next(); // example: take first tag
//                            tagId = safeTagId(t);
//                            tagValue = t.getValue() != null ? t.getValue().toString() : "";
//                        }
//                    }
//
//                    rows.add(new Row(networkName, safeName(device), folderName,
//                            ord, name, value, tagId, tagValue));
//
//                    System.out.println("DEBUG: Point found: " + name + " (ORD: " + ord + ")");
//                }
//            }
//        }
//    }
private void traverseDevice(BDevice device, String networkName, List<Row> rows) {
    System.out.println("DEBUG: Device found: " + safeName(device));

    for (BComponent child : device.getChildComponents()) {
        if (child instanceof BPointDeviceExt) {
            BPointDeviceExt pointDevice = (BPointDeviceExt) child;
            String folderName = safeName(pointDevice);
            System.out.println("DEBUG: PointDeviceExt found: " + folderName);

            BControlPoint[] points = pointDevice.getPoints();
            for (BControlPoint pt : points) {
                String ord = safeNavOrd(pt);
                String name = safeName(pt);
                String value = safeReadPointValue(pt);

                // Collect all tags
                String tagHtml = "";
                if (pt instanceof Entity) {
                    Tags tags = ((Entity) pt).tags();
                    if (!tags.isEmpty()) {
                        StringBuilder sb = new StringBuilder();
                        sb.append("<select>");
                        for (Tag t : tags) {
                            String tId = safeTagId(t);
                            String tVal = t.getValue() != null ? t.getValue().toString() : "";
                            sb.append("<option>").append(escapeHtml(tId + " : " + tVal)).append("</option>");
                        }
                        sb.append("</select>");
                        tagHtml = sb.toString();
                    }
                }

                rows.add(new Row(networkName, safeName(device), folderName,
                        ord, name, value, tagHtml, "")); // tagValue column is not used here

                System.out.println("DEBUG: Point found: " + name + " (ORD: " + ord + ")");
            }
        }
    }
}

    private void addPointToRows(BControlPoint pt, String networkName, BDevice device, String folderName, List<Row> rows) {
        String ord = safeNavOrd(pt);
        String name = safeName(pt);
        String value = safeReadPointValue(pt);

        String tagId = "";
        String tagValue = "";

        if (pt instanceof Entity) {
            Tags tags = ((Entity) pt).tags();
            if (!tags.isEmpty()) {
                Tag t = tags.iterator().next(); // just take first tag
                tagId = safeTagId(t);
                tagValue = t.getValue() != null ? t.getValue().toString() : "";
            }
        }

        rows.add(new Row(networkName, safeName(device), folderName, ord, name, value, tagId, tagValue));
        System.out.println("DEBUG: Point found: " + name + " (ORD: " + ord + ")");
    }

    private String safeName(BComponent comp) { try { return comp.getName(); } catch (Exception e) { return ""; } }
    private String safeNavOrd(BComponent comp) { try { return comp.getNavOrd().toString(); } catch (Exception e) { return ""; } }
    private String safeReadPointValue(BControlPoint pt) {
        try {
            Object val = pt.getOutStatusValue();
            return val != null ? val.toString() : "";
        } catch (Throwable t) { return ""; }
    }
    private String safeTagId(Tag t) { try { return t.getId().toString(); } catch (Exception e) { return ""; } }
    private String escapeHtml(String s) { if (s == null) return ""; return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;"); }
}
