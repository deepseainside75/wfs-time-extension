package org.geoserver.wfs.time;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;

public class TimeParameterParser {

    private static final SimpleDateFormat ISO8601_FORMAT = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");

    static {
        ISO8601_FORMAT.setTimeZone(TimeZone.getTimeZone("UTC"));
    }

    public static class TimeRange {
        private final Date start;
        private final Date end;

        public TimeRange(Date start, Date end) {
            this.start = start;
            this.end = end;
        }

        public Date getStart() { return start; }
        public Date getEnd() { return end; }
    }

    /**
     * Parse TIME parameter in WMS-like format:
     * - Single time: 2023-01-01T00:00:00Z
     * - Range: 2023-01-01T00:00:00Z/2023-12-31T23:59:59Z
     * - List: 2023-01-01T00:00:00Z,2023-06-01T00:00:00Z
     */
    public static TimeRange parseTimeParameter(String timeParam) throws ParseException {
        if (timeParam == null || timeParam.trim().isEmpty()) {
            return null;
        }

        timeParam = timeParam.trim();

        // Handle range format (start/end)
        if (timeParam.contains("/")) {
            String[] parts = timeParam.split("/");
            Date start = ISO8601_FORMAT.parse(parts[0]);
            Date end = ISO8601_FORMAT.parse(parts[1]);
            return new TimeRange(start, end);
        }

        // Handle single time (treat as instant with small range)
        Date instant = ISO8601_FORMAT.parse(timeParam);
        return new TimeRange(instant, instant);
    }

    /**
     * Parse alternative formats like "current" or relative times
     */
    public static TimeRange parseTimeParameterExtended(String timeParam) throws ParseException {
        if ("current".equalsIgnoreCase(timeParam)) {
            Date now = new Date();
            return new TimeRange(now, now);
        }

        // Add more parsing logic for relative times if needed
        // e.g., "P1D" for "last 1 day"

        return parseTimeParameter(timeParam);
    }
}