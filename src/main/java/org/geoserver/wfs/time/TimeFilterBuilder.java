package org.geoserver.wfs.time;

import org.geotools.factory.CommonFactoryFinder;
import org.geotools.filter.text.cql2.CQLException;
import org.geotools.filter.text.ecql.ECQL;
import org.opengis.filter.Filter;
import org.opengis.filter.FilterFactory2;
import org.opengis.filter.expression.PropertyName;

import java.text.ParseException;
import java.util.Date;

public class TimeFilterBuilder {

    private static final FilterFactory2 filterFactory = (FilterFactory2) CommonFactoryFinder.getFilterFactory();

    /**
     * Build a temporal filter for a given time attribute and time range
     */
    public static Filter buildTimeFilter(String timeAttribute,
                                         TimeParameterParser.TimeRange timeRange) {
        if (timeRange == null || timeAttribute == null) {
            return Filter.INCLUDE;
        }

        PropertyName propertyName = filterFactory.property(timeAttribute);

        Date start = timeRange.getStart();
        Date end = timeRange.getEnd();

        // If start and end are the same (instant), use equals
        if (start.equals(end)) {
            return filterFactory.equals(propertyName, filterFactory.literal(start));
        }

        // Otherwise, create a BETWEEN filter
        Filter afterStart = filterFactory.greaterOrEqual(propertyName,
                filterFactory.literal(start));
        Filter beforeEnd = filterFactory.lessOrEqual(propertyName,
                filterFactory.literal(end));

        return filterFactory.and(afterStart, beforeEnd);
    }

    /**
     * Combine existing filter with time filter
     */
    public static Filter combineFilters(Filter existingFilter, Filter timeFilter) {
        if (existingFilter == null || existingFilter == Filter.INCLUDE) {
            return timeFilter;
        }
        if (timeFilter == null || timeFilter == Filter.INCLUDE) {
            return existingFilter;
        }

        return filterFactory.and(existingFilter, timeFilter);
    }

    /**
     * Build filter from CQL string and combine with time filter
     */
    public static Filter buildCombinedFilter(String cqlFilter,
                                             String timeAttribute,
                                             String timeParam) throws CQLException, ParseException {
        Filter baseFilter = Filter.INCLUDE;
        if (cqlFilter != null && !cqlFilter.trim().isEmpty()) {
            baseFilter = (Filter) ECQL.toFilter(cqlFilter);
        }

        TimeParameterParser.TimeRange timeRange =
                TimeParameterParser.parseTimeParameter(timeParam);
        Filter timeFilter = buildTimeFilter(timeAttribute, timeRange);

        return combineFilters(baseFilter, timeFilter);
    }
}
