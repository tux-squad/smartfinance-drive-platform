package com.smartfinance.smartfinancedriveplatform.shared.infrastructure.fx;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.smartfinance.smartfinancedriveplatform.shared.application.outboundservices.ExchangeRateService;
import com.smartfinance.smartfinancedriveplatform.shared.domain.model.valueobjects.ExchangeRateInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Map;

/**
 * Implementation of {@link ExchangeRateService} querying free public USD/PEN exchange rate APIs
 * (apis.net.pe SUNAT primary, open.er-api.com fallback) with in-memory TTL caching and default fallback.
 */
@Service
public class SunatExchangeRateServiceImpl implements ExchangeRateService {

    private static final Logger LOGGER = LoggerFactory.getLogger(SunatExchangeRateServiceImpl.class);
    private static final BigDecimal DEFAULT_RATE = new BigDecimal("3.75");

    private final RestClient sunatClient;
    private final RestClient openErClient;
    private final BigDecimal fallbackRate;
    private final long cacheTtlMs;

    private volatile ExchangeRateInfo cachedRate;
    private volatile long cacheExpiresAtMs;

    @Autowired
    public SunatExchangeRateServiceImpl(
            @Value("${fx.sunat.base-url:https://api.apis.net.pe}") String sunatBaseUrl,
            @Value("${fx.open-er.base-url:https://open.er-api.com}") String openErBaseUrl,
            @Value("${analytics.fx.pen-to-usd:3.75}") BigDecimal configuredFallbackRate,
            @Value("${fx.cache-ttl-ms:21600000}") long cacheTtlMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(3000);
        requestFactory.setReadTimeout(5000);

        this.sunatClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(sunatBaseUrl)
                .defaultHeader(HttpHeaders.ACCEPT, "application/json")
                .build();
        this.openErClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(openErBaseUrl)
                .defaultHeader(HttpHeaders.ACCEPT, "application/json")
                .build();
        this.fallbackRate = (configuredFallbackRate != null && configuredFallbackRate.compareTo(BigDecimal.ZERO) > 0)
                ? configuredFallbackRate
                : DEFAULT_RATE;
        this.cacheTtlMs = Math.max(0L, cacheTtlMs);
    }

    public SunatExchangeRateServiceImpl(RestClient sunatClient, RestClient openErClient, BigDecimal fallbackRate, long cacheTtlMs) {
        this.sunatClient = sunatClient;
        this.openErClient = openErClient;
        this.fallbackRate = (fallbackRate != null && fallbackRate.compareTo(BigDecimal.ZERO) > 0) ? fallbackRate : DEFAULT_RATE;
        this.cacheTtlMs = Math.max(0L, cacheTtlMs);
    }

    @Override
    public ExchangeRateInfo getUsdToPenRate() {
        long nowMs = System.currentTimeMillis();
        ExchangeRateInfo current = this.cachedRate;
        if (current != null && nowMs < this.cacheExpiresAtMs) {
            return current;
        }

        synchronized (this) {
            nowMs = System.currentTimeMillis();
            if (this.cachedRate != null && nowMs < this.cacheExpiresAtMs) {
                return this.cachedRate;
            }

            ExchangeRateInfo live = fetchFromSunat();
            if (live == null) {
                live = fetchFromOpenErApi();
            }
            if (live != null) {
                this.cachedRate = live;
                this.cacheExpiresAtMs = nowMs + this.cacheTtlMs;
                return live;
            }

            if (this.cachedRate != null) {
                LOGGER.warn("Live FX providers unavailable; reusing last cached rate {} from {}",
                        this.cachedRate.effectiveRate(), this.cachedRate.source());
                this.cacheExpiresAtMs = nowMs + Math.min(this.cacheTtlMs, 300_000L);
                return this.cachedRate;
            }

            return new ExchangeRateInfo(
                    "USD",
                    "PEN",
                    fallbackRate,
                    fallbackRate,
                    fallbackRate,
                    "CONFIGURED_DEFAULT",
                    null,
                    Instant.now()
            );
        }
    }

    private ExchangeRateInfo fetchFromSunat() {
        try {
            SunatFxResponse response = sunatClient.get()
                    .uri("/v1/tipo-cambio-sunat")
                    .retrieve()
                    .body(SunatFxResponse.class);

            if (response != null && response.venta() != null && response.venta().compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal buy = (response.compra() != null && response.compra().compareTo(BigDecimal.ZERO) > 0)
                        ? response.compra()
                        : response.venta();
                BigDecimal sell = response.venta();
                return new ExchangeRateInfo(
                        "USD",
                        "PEN",
                        buy,
                        sell,
                        sell,
                        "SUNAT",
                        response.fecha(),
                        Instant.now()
                );
            }
        } catch (Exception e) {
            LOGGER.warn("SUNAT FX API query failed: {}. Trying open.er-api.com fallback...", e.getMessage());
        }
        return null;
    }

    private ExchangeRateInfo fetchFromOpenErApi() {
        try {
            OpenErResponse response = openErClient.get()
                    .uri("/v6/latest/USD")
                    .retrieve()
                    .body(OpenErResponse.class);

            if (response != null && "success".equalsIgnoreCase(response.result()) && response.rates() != null) {
                BigDecimal pen = response.rates().get("PEN");
                if (pen != null && pen.compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal rounded = pen.setScale(4, RoundingMode.HALF_UP);
                    return new ExchangeRateInfo(
                            "USD",
                            "PEN",
                            rounded,
                            rounded,
                            rounded,
                            "OPEN_ER_API",
                            response.timeLastUpdateUtc(),
                            Instant.now()
                    );
                }
            }
        } catch (Exception e) {
            LOGGER.warn("open.er-api.com FX fallback failed: {}", e.getMessage());
        }
        return null;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SunatFxResponse(
            String origen,
            BigDecimal compra,
            BigDecimal venta,
            String moneda,
            String fecha
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record OpenErResponse(
            String result,
            @com.fasterxml.jackson.annotation.JsonProperty("time_last_update_utc") String timeLastUpdateUtc,
            Map<String, BigDecimal> rates
    ) {}
}
