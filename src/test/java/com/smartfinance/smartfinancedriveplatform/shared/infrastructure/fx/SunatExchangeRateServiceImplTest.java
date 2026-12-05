package com.smartfinance.smartfinancedriveplatform.shared.infrastructure.fx;

import com.smartfinance.smartfinancedriveplatform.shared.domain.model.valueobjects.ExchangeRateInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@DisplayName("SunatExchangeRateServiceImpl Unit Tests")
class SunatExchangeRateServiceImplTest {

    private MockRestServiceServer sunatServer;
    private MockRestServiceServer openErServer;
    private SunatExchangeRateServiceImpl service;

    @BeforeEach
    void setUp() {
        RestClient.Builder sunatBuilder = RestClient.builder().baseUrl("https://api.apis.net.pe");
        sunatServer = MockRestServiceServer.bindTo(sunatBuilder).build();

        RestClient.Builder openErBuilder = RestClient.builder().baseUrl("https://open.er-api.com");
        openErServer = MockRestServiceServer.bindTo(openErBuilder).build();

        service = new SunatExchangeRateServiceImpl(
                sunatBuilder.build(),
                openErBuilder.build(),
                new BigDecimal("3.75"),
                21600000L
        );
    }

    @Test
    @DisplayName("Should return live SUNAT exchange rate and cache subsequent calls")
    void shouldReturnSunatRateAndCache() {
        sunatServer.expect(requestTo("https://api.apis.net.pe/v1/tipo-cambio-sunat"))
                .andRespond(withSuccess(
                        "{\"origen\":\"SUNAT\",\"compra\":3.474,\"venta\":3.478,\"moneda\":\"USD\",\"fecha\":\"2026-12-05\"}",
                        MediaType.APPLICATION_JSON
                ));

        ExchangeRateInfo first = service.getUsdToPenRate();
        ExchangeRateInfo second = service.getUsdToPenRate();

        assertEquals("SUNAT", first.source());
        assertEquals(new BigDecimal("3.474"), first.buyRate());
        assertEquals(new BigDecimal("3.478"), first.sellRate());
        assertEquals(new BigDecimal("3.478"), first.effectiveRate());
        assertEquals("2026-12-05", first.date());
        assertSame(first, second);
        sunatServer.verify();
    }

    @Test
    @DisplayName("Should fallback to open.er-api.com when SUNAT API fails")
    void shouldFallbackToOpenErApiWhenSunatFails() {
        sunatServer.expect(requestTo("https://api.apis.net.pe/v1/tipo-cambio-sunat"))
                .andRespond(withServerError());
        openErServer.expect(requestTo("https://open.er-api.com/v6/latest/USD"))
                .andRespond(withSuccess(
                        "{\"result\":\"success\",\"time_last_update_utc\":\"Sat, 05 Dec 2026 00:02:31 +0000\",\"rates\":{\"PEN\":3.478524}}",
                        MediaType.APPLICATION_JSON
                ));

        ExchangeRateInfo result = service.getUsdToPenRate();

        assertEquals("OPEN_ER_API", result.source());
        assertEquals(new BigDecimal("3.4785"), result.effectiveRate());
        sunatServer.verify();
        openErServer.verify();
    }

    @Test
    @DisplayName("Should fallback to configured default 3.75 when both live providers fail")
    void shouldFallbackToDefaultWhenBothProvidersFail() {
        sunatServer.expect(requestTo("https://api.apis.net.pe/v1/tipo-cambio-sunat"))
                .andRespond(withServerError());
        openErServer.expect(requestTo("https://open.er-api.com/v6/latest/USD"))
                .andRespond(withServerError());

        ExchangeRateInfo result = service.getUsdToPenRate();

        assertEquals("CONFIGURED_DEFAULT", result.source());
        assertEquals(new BigDecimal("3.75"), result.effectiveRate());
    }
}
