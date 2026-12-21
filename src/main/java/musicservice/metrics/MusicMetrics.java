package musicservice.metrics;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.Counter;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MusicMetrics implements AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(MusicMetrics.class);
    private static final int METRICS_PORT = 8081;
    private final PrometheusMeterRegistry registry;
    private final Counter operationsTotal;
    private final Counter operationsSuccessTotal;
    private final Counter operationsErrorTotal;
    private final Counter trackPlaybackSuccessTotal;
    private final Counter trackUnavailableTotal;
    private HttpServer server;

    public MusicMetrics() {
        registry = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
        operationsTotal = Counter.builder("application.operations")
                .description("Total number of application operations").register(registry);
        operationsSuccessTotal = Counter.builder("application.operations.success")
                .description("Total number of successful operations").register(registry);
        operationsErrorTotal = Counter.builder("application.operations.error")
                .description("Total number of failed operations").register(registry);
        //Успешные воспроизведения
        trackPlaybackSuccessTotal = Counter.builder("music.track.playback")
                .description("Total number of successful track playbacks").register(registry);
        trackUnavailableTotal = Counter.builder("music.track.unavailable")
                .description("Total number of attempts to play an unavailable track").register(registry);
    }

    public void startServer() throws IOException {
        if (server != null) {
            return;
        }
        server = HttpServer.create(new InetSocketAddress(METRICS_PORT), 0);
        server.createContext("/metrics", exchange -> {
            byte[] bytes = scrape().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; version=0.0.4; charset=utf-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            } finally {
                exchange.close();
            }
        });
        server.start();
        log.info("Эндпоинт метрик: http://localhost:{}/metrics", METRICS_PORT);
    }

    public String scrape() {
        return registry.scrape();
    }

    public void recordSuccess() {
        operationsTotal.increment();
        operationsSuccessTotal.increment();
    }

    public void recordError() {
        operationsTotal.increment();
        operationsErrorTotal.increment();
    }

    public void recordTrackPlaySuccess() {
        trackPlaybackSuccessTotal.increment();
        recordSuccess();
    }

    public void recordTrackUnavailable() {
        trackUnavailableTotal.increment();
        recordError();
    }

    @Override
    public void close() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        registry.close();
    }
}
