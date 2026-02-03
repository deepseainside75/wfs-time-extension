package org.geoserver.wfs.time;

import org.geoserver.catalog.Catalog;
import org.geoserver.catalog.FeatureTypeInfo;
import org.geoserver.catalog.LayerInfo;
import org.geoserver.catalog.ResourceInfo;
import org.geoserver.ows.AbstractDispatcherCallback;
import org.geoserver.ows.Request;
import org.geoserver.platform.Operation;
import org.geoserver.platform.ServiceException;
import org.geoserver.wfs.request.GetFeatureRequest;
import org.geoserver.wfs.request.Query;
import org.geotools.factory.CommonFactoryFinder;
import org.opengis.filter.Filter;
import org.opengis.filter.FilterFactory2;
import org.springframework.beans.factory.annotation.Autowired;

import javax.servlet.http.HttpServletRequest;
import java.text.ParseException;
import java.util.List;

public class TimeEnabledWFSCallback extends AbstractDispatcherCallback {

    @Autowired
    private Catalog catalog;

    private static final FilterFactory2 filterFactory = (FilterFactory2)CommonFactoryFinder.getFilterFactory();
    private static final String TIME_PARAM = "TIME";

    @Override
    public Operation operationDispatched(Request request, Operation operation) {
        // Only process WFS GetFeature requests
        if (!"GetFeature".equalsIgnoreCase(request.getRequest()) ||
                !"WFS".equalsIgnoreCase(request.getService())) {
            return operation;
        }

        HttpServletRequest httpRequest = request.getHttpRequest();
        String timeParam = httpRequest.getParameter(TIME_PARAM);

        if (timeParam == null || timeParam.trim().isEmpty()) {
            return operation;
        }

        try {
            // Get the GetFeatureRequest
            Object[] parameters = operation.getParameters();
            if (parameters != null && parameters.length > 0 &&
                    parameters[0] instanceof GetFeatureRequest) {

                GetFeatureRequest getFeature = (GetFeatureRequest) parameters[0];
                processTimeParameter(getFeature, timeParam);
            }
        } catch (Exception e) {
            throw new ServiceException("Error processing TIME parameter: " + e.getMessage(), e);
        }

        return operation;
    }

    private void processTimeParameter(GetFeatureRequest getFeature, String timeParam)
            throws ParseException {

        List<Query> queries = getFeature.getQueries();

        for (Query query : queries) {
            // Get layer info to find time attribute
            String typeName = query.getTypeNames().get(0).getLocalPart();
            LayerInfo layerInfo = catalog.getLayerByName(typeName);

            if (layerInfo == null) {
                continue;
            }

            ResourceInfo resourceInfo = layerInfo.getResource();
            if (!(resourceInfo instanceof FeatureTypeInfo)) {
                continue;
            }

            // Get time attribute from layer metadata
            String timeAttribute = getTimeAttribute(resourceInfo);
            if (timeAttribute == null) {
                continue;
            }

            // Parse time parameter and build filter
            TimeParameterParser.TimeRange timeRange =
                    TimeParameterParser.parseTimeParameter(timeParam);
            Filter timeFilter = TimeFilterBuilder.buildTimeFilter(timeAttribute, timeRange);

            // Combine with existing filter
            Filter existingFilter = (Filter) query.getFilter();
            Filter combinedFilter = TimeFilterBuilder.combineFilters(existingFilter, timeFilter);

            query.setFilter((org.geotools.api.filter.Filter) combinedFilter);
        }
    }

    /**
     * Get the time attribute name from layer metadata
     * This should match your WMS time dimension configuration
     */
    private String getTimeAttribute(ResourceInfo resourceInfo) {
        // Option 1: Read from metadata
        Object timeAttr = resourceInfo.getMetadata().get("time");
        if (timeAttr != null) {
            return timeAttr.toString();
        }

        // Option 2: Check for DimensionInfo (WMS TIME dimension)
        org.geoserver.catalog.DimensionInfo dimInfo =
                (org.geoserver.catalog.DimensionInfo)
                        resourceInfo.getMetadata().get(org.geoserver.catalog.ResourceInfo.TIME);

        if (dimInfo != null && dimInfo.getAttribute() != null) {
            return dimInfo.getAttribute();
        }

        return null;
    }
}