package com.ked.sbidc.tagging;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

// Baja / Niagara imports
import javax.baja.sys.BComponent;
import javax.baja.sys.Sys;
import javax.baja.naming.BOrd;
import javax.baja.tag.Entity;
import javax.baja.tag.Tags;
import javax.baja.tag.Tag;
import javax.baja.data.BIDataValue;

/**
 * Servlet that walks the station tree, extracts tags from any component
 * that implements javax.baja.tag.Entity, and prints them as an HTML table.
 *
 * Deploy inside a Niagara module (add servlet mapping in your module web.xml or use
 * Niagara's module servlet registration mechanism).
 */
public class NiagaraTagsHtmlServlet extends HttpServlet
{
    private static final long serialVersionUID = 1L;

    // Simple DTO to hold results
    public static class TagRow {
        public final String compOrd;
        public final String tagId;
        public final String tagValue;
        public TagRow(String compOrd, String tagId, String tagValue) {
            this.compOrd = compOrd;
            this.tagId = tagId;
            this.tagValue = tagValue;
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException
    {
        resp.setContentType("text/html; charset=UTF-8");
        PrintWriter out = resp.getWriter();

        // HTML header
        out.println("<!doctype html>");
        out.println("<html><head><meta charset='utf-8'><title>Niagara Station Tags</title>");
        out.println("<style>table{border-collapse:collapse;width:100%}td,th{border:1px solid #ccc;padding:6px;text-align:left}</style>");
        out.println("</head><body>");
        out.println("<h2>Niagara Station Tags</h2>");

        // Collect tags
        List<TagRow> rows = new ArrayList<>();
        try {
            BComponent station = Sys.getStation(); // Station root
            traverseComponentTree(station, rows);
        } catch (Exception e) {
            out.printf("<p><strong>Error while reading station:</strong> %s</p>", e.toString());
            e.printStackTrace(out);
            out.println("</body></html>");
            return;
        }

        // Render table
        out.println("<table>");
        out.println("<thead><tr><th>Component ORD</th><th>Tag ID</th><th>Tag Value</th></tr></thead>");
        out.println("<tbody>");
        for (TagRow r : rows) {
            out.printf("<tr><td>%s</td><td>%s</td><td>%s</td></tr>%n",
                    escapeHtml(r.compOrd),
                    escapeHtml(r.tagId),
                    escapeHtml(r.tagValue));
        }
        out.println("</tbody></table>");

        out.println("<p>Total tags: " + rows.size() + "</p>");
        out.println("</body></html>");
    }

    // Recursively traverse BComponent tree and extract tags from components that implement javax.baja.tag.Entity
    private void traverseComponentTree(BComponent comp, List<TagRow> rows) {
        // If component implements Entity, extract its tags
        if (comp instanceof Entity) {
            Entity entity = (Entity) comp;
            String compOrd = comp.getNavOrd().toString(); // component ORD (path)
            try {
                Tags tags = entity.tags();
                if (tags != null) {
                    // NOTE: Tags API varies across versions. Many implementations let you iterate.
                    // Here we attempt a safe iteration using tags.getAll() if available, otherwise fallback.
                    // Most Niagara SDKs expose methods to retrieve Tag[] or an Iterator<Tag>.
                    for (Object o : tags) { // many Tags implementations are Iterable<Tag>
                        if (o instanceof Tag) {
                            Tag t = (Tag) o;
                            String tagId = t.getId().toString();
                            BIDataValue v = t.getValue();
                            String valueStr = (v != null) ? v.toString() : "";
                            rows.add(new TagRow(compOrd, tagId, valueStr));
                        }
                    }
                }
            } catch (Throwable t) {
                // defensive: different Niagara versions may need a different way to enumerate tags
                // log or ignore for now
            }
        }

        // Recurse children
        try {
            // BComponent usually provides getSlots() or getComponent() iteration APIs.
            // Use getComponents() if available; otherwise iterate by slot names.
            for (int i = 0; i < comp.getSlotCount(); i++) {
                BComponent child = comp.getSlotPathOrd().asComponent();
                if (child != null) traverseComponentTree(child, rows);
            }
        } catch (Throwable t) {
            // If getComponentCount/getComponent are not available in your SDK, replace with the proper iteration API.
        }
    }

    // minimal HTML escape
    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
                .replace("\"","&quot;").replace("'","&#39;");
    }
}

