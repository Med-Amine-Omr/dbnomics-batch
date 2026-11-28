package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import com.amineomrani.dbnomics.application.port.out.DatasetQuery;
import com.amineomrani.dbnomics.application.port.out.ObservationSource;
import com.amineomrani.dbnomics.application.port.out.ObservationSourceException;
import com.amineomrani.dbnomics.application.port.out.SourcePage;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * {@link ObservationSource} backed by the DBnomics REST API.
 *
 * <p>Calls {@code GET /series/{provider}/{dataset}} with {@code observations=1} so that every
 * series comes with its observations, and translates the response with {@link DbnomicsSeriesMapper}.
 */
class DbnomicsObservationSource implements ObservationSource {

    private static final Logger log = LoggerFactory.getLogger(DbnomicsObservationSource.class);

    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private final DbnomicsSeriesMapper mapper = new DbnomicsSeriesMapper();

    DbnomicsObservationSource(RestClient restClient, JsonMapper jsonMapper) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.jsonMapper = Objects.requireNonNull(jsonMapper, "jsonMapper must not be null");
    }

    @Override
    public SourcePage fetchPage(DatasetQuery query, int offset, int pageSize) {
        Objects.requireNonNull(query, "query must not be null");
        if (offset < 0 || pageSize < 1) {
            throw new IllegalArgumentException("offset must be >= 0 and pageSize >= 1");
        }

        DbnomicsSeriesResponse response = get(query, offset, pageSize);
        if (response == null || response.series() == null) {
            throw new ObservationSourceException("Empty response from DBnomics for " + describe(query, offset));
        }

        List<DbnomicsSeriesResponse.Series> docs = response.series().docs() == null
                ? List.of() : response.series().docs();
        List<RawObservation> observations = mapper.toRawObservations(docs, response.dataset());
        log.debug("Fetched {} series ({} observations) for {}", docs.size(), observations.size(), describe(query, offset));
        return new SourcePage(observations, offset, docs.size(), response.series().numFound());
    }

    private DbnomicsSeriesResponse get(DatasetQuery query, int offset, int pageSize) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> {
                        uriBuilder.path("/series/{provider}/{dataset}")
                                .queryParam("observations", 1)
                                .queryParam("offset", offset)
                                .queryParam("limit", pageSize);
                        Map<String, Object> variables = new HashMap<>();
                        variables.put("provider", query.providerCode());
                        variables.put("dataset", query.datasetCode());
                        if (!query.dimensionFilters().isEmpty()) {
                            uriBuilder.queryParam("dimensions", "{dimensions}");
                            variables.put("dimensions", jsonMapper.writeValueAsString(query.dimensionFilters()));
                        }
                        return uriBuilder.build(variables);
                    })
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw new ObservationSourceException("DBnomics answered " + response.getStatusCode()
                                + " for " + request.getURI().getPath());
                    })
                    .body(DbnomicsSeriesResponse.class);
        } catch (ResourceAccessException e) {
            throw new ObservationSourceException("DBnomics is unreachable for " + describe(query, offset), e);
        } catch (RestClientException e) {
            throw new ObservationSourceException("Unreadable DBnomics response for " + describe(query, offset), e);
        }
    }

    private static String describe(DatasetQuery query, int offset) {
        return query.providerCode() + "/" + query.datasetCode() + " at offset " + offset;
    }
}
