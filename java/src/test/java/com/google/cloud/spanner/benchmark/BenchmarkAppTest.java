package com.google.cloud.spanner.benchmark;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.NoCredentials;
import com.google.cloud.spanner.SpannerOptions;
import io.opentelemetry.api.metrics.Meter;
import io.opentelemetry.sdk.metrics.Aggregation;
import io.opentelemetry.sdk.metrics.InstrumentSelector;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.metrics.View;
import org.junit.Test;

public class BenchmarkAppTest extends AbstractBenchmarkTest {

  @Test
  public void testPointSelectBenchmarkRuns() throws Exception {
    Thread thread =
        new Thread(
            () -> {
              try {
                new picocli.CommandLine(new BenchmarkApp())
                    .execute(
                        new String[] {
                          "-p",
                          "my-project",
                          "-i",
                          "my-instance",
                          "-d",
                          "my-database",
                          "--host",
                          "http://localhost:" + port,
                          "point-select",
                          "-t",
                          "my_table",
                          "--tps",
                          "10",
                          "--threads",
                          "2"
                        });
              } catch (Exception e) {
                System.out.println("App terminated: " + e.getMessage());
              }
            });

    thread.start();

    waitForRequest(r -> r.getSql().contains("SELECT * FROM my_table"), thread);

    // Interrupt the thread to stop the infinite loop
    thread.interrupt();
    thread.join(5000); // Wait for it to finish
    assertTrue("Thread should have finished", !thread.isAlive());
    assertNoErrors();
  }

  @Test
  public void testSelectAndUpdateBenchmarkRuns() throws Exception {
    Thread thread =
        new Thread(
            () -> {
              try {
                new picocli.CommandLine(new BenchmarkApp())
                    .execute(
                        new String[] {
                          "-p",
                          "my-project",
                          "-i",
                          "my-instance",
                          "-d",
                          "my-database",
                          "--host",
                          "http://localhost:" + port,
                          "select-update",
                          "-t",
                          "my_table",
                          "--tps",
                          "10",
                          "--threads",
                          "2"
                        });
              } catch (Exception e) {
                System.out.println("App terminated: " + e.getMessage());
              }
            });

    thread.start();

    waitForRequest(
        r -> r.getSql().contains("UPDATE my_table") || r.getSql().contains("INSERT INTO my_table"),
        thread);

    // Interrupt the thread to stop the infinite loop
    thread.interrupt();
    thread.join(5000); // Wait for it to finish
    assertTrue("Thread should have finished", !thread.isAlive());
    assertNoErrors();
  }

  @Test
  public void testPointSelectBenchmarkSpikyRuns() throws Exception {
    Thread thread =
        new Thread(
            () -> {
              try {
                new picocli.CommandLine(new BenchmarkApp())
                    .execute(
                        new String[] {
                          "-p",
                          "my-project",
                          "-i",
                          "my-instance",
                          "-d",
                          "my-database",
                          "--host",
                          "http://localhost:" + port,
                          "point-select",
                          "-t",
                          "my_table",
                          "--tps",
                          "10",
                          "--threads",
                          "2",
                          "--load-type",
                          "SPIKY",
                          "--burst-factor",
                          "2.0",
                          "--burst-duration",
                          "0.5",
                          "--burst-fraction",
                          "0.2"
                        });
              } catch (Exception e) {
                System.out.println("App terminated: " + e.getMessage());
              }
            });

    thread.start();

    waitForRequest(r -> r.getSql().contains("SELECT * FROM my_table"), thread);

    // Interrupt the thread to stop the infinite loop
    thread.interrupt();
    thread.join(5000); // Wait for it to finish
    assertTrue("Thread should have finished", !thread.isAlive());
    assertNoErrors();
  }

  @Test
  public void testPointSelectBenchmarkGradualRuns() throws Exception {
    Thread thread =
        new Thread(
            () -> {
              try {
                new picocli.CommandLine(new BenchmarkApp())
                    .execute(
                        new String[] {
                          "-p",
                          "my-project",
                          "-i",
                          "my-instance",
                          "-d",
                          "my-database",
                          "--host",
                          "http://localhost:" + port,
                          "point-select",
                          "-t",
                          "my_table",
                          "--tps",
                          "10",
                          "--threads",
                          "2",
                          "--load-type",
                          "GRADUAL",
                          "--cycle-duration",
                          "10s",
                          "--peak-factor",
                          "2.0"
                        });
              } catch (Exception e) {
                System.out.println("App terminated: " + e.getMessage());
              }
            });

    thread.start();

    waitForRequest(r -> r.getSql().contains("SELECT * FROM my_table"), thread);

    // Interrupt the thread to stop the infinite loop
    thread.interrupt();
    thread.join(5000); // Wait for it to finish
    assertTrue("Thread should have finished", !thread.isAlive());
    assertNoErrors();
  }

  @Test
  public void testReadLargeResultSetBenchmarkRuns() throws Exception {
    Thread thread =
        new Thread(
            () -> {
              try {
                new picocli.CommandLine(new BenchmarkApp())
                    .execute(
                        new String[] {
                          "-p",
                          "my-project",
                          "-i",
                          "my-instance",
                          "-d",
                          "my-database",
                          "--host",
                          "http://localhost:" + port,
                          "read-large-result-set",
                          "-t",
                          "my_table",
                          "--num-rows",
                          "10",
                          "--tps",
                          "10",
                          "--threads",
                          "2"
                        });
              } catch (Exception e) {
                System.out.println("App terminated: " + e.getMessage());
              }
            });

    thread.start();

    waitForRequest(r -> r.getSql().contains("SELECT\n  MOD(FARM_FINGERPRINT"), thread);

    // Interrupt the thread to stop the infinite loop
    thread.interrupt();
    thread.join(5000); // Wait for it to finish
    assertTrue("Thread should have finished", !thread.isAlive());
    assertNoErrors();
  }

  @Test
  public void testReadNarrowResultSetBenchmarkRuns() throws Exception {
    Thread thread =
        new Thread(
            () -> {
              try {
                new picocli.CommandLine(new BenchmarkApp())
                    .execute(
                        new String[] {
                          "-p",
                          "my-project",
                          "-i",
                          "my-instance",
                          "-d",
                          "my-database",
                          "--host",
                          "http://localhost:" + port,
                          "read-narrow-result-set",
                          "-t",
                          "my_table",
                          "--num-rows",
                          "10",
                          "--tps",
                          "10",
                          "--threads",
                          "2"
                        });
              } catch (Exception e) {
                System.out.println("App terminated: " + e.getMessage());
              }
            });

    thread.start();

    waitForRequest(r -> r.getSql().contains("AS random_int64_1"), thread);

    // Interrupt the thread to stop the infinite loop
    thread.interrupt();
    thread.join(5000); // Wait for it to finish
    assertTrue("Thread should have finished", !thread.isAlive());
    assertNoErrors();
  }

  @Test
  public void testTpccBenchmarkRuns() throws Exception {
    Thread thread =
        new Thread(
            () -> {
              try {
                new picocli.CommandLine(new BenchmarkApp())
                    .execute(
                        new String[] {
                          "-p",
                          "my-project",
                          "-i",
                          "my-instance",
                          "-d",
                          "my-database",
                          "--duration",
                          "2s",
                          "--host",
                          "http://localhost:" + port,
                          "tpcc",
                          "--warehouses",
                          "1",
                          "--clients",
                          "2",
                          "--items",
                          "100"
                        });
              } catch (Exception e) {
                System.out.println("App terminated: " + e.getMessage());
              }
            });

    thread.start();

    waitForRequest(r -> r.getSql().contains("SELECT COUNT(*) FROM warehouse"), thread);

    thread.join(10000); // Wait for TPCC to naturally finish because of the 2s duration
  }

  @Test
  public void testMetricsCollection() throws Exception {
    Thread thread =
        new Thread(
            () -> {
              try {
                new picocli.CommandLine(new BenchmarkApp())
                    .execute(
                        new String[] {
                          "-p",
                          "my-project",
                          "-i",
                          "my-instance",
                          "-d",
                          "my-database",
                          "--host",
                          "http://localhost:" + port,
                          "--resource-probe-interval",
                          "1s",
                          "point-select",
                          "-t",
                          "my_table",
                          "--tps",
                          "10",
                          "--threads",
                          "2"
                        });
              } catch (Exception e) {
                System.out.println("App terminated: " + e.getMessage());
              }
            });

    thread.start();

    // Let it run briefly to collect metrics
    long startTime = System.currentTimeMillis();
    boolean hasMetrics = false;
    boolean verifiedAttributes = false;
    boolean hasMemoryUsage = false;
    boolean hasCpuUtilization = false;

    while (System.currentTimeMillis() - startTime < 6000) {
      java.util.Collection<io.opentelemetry.sdk.metrics.data.MetricData> metricData =
          metricReader.collectAllMetrics();
      io.opentelemetry.sdk.metrics.data.MetricData opCount =
          metricData.stream()
              .filter(md -> md.getName().equals(BenchmarkApp.OPERATION_COUNT_NAME))
              .findFirst()
              .orElse(null);
      io.opentelemetry.sdk.metrics.data.MetricData mem =
          metricData.stream()
              .filter(md -> md.getName().equals(BenchmarkApp.MEMORY_USAGE_NAME))
              .findFirst()
              .orElse(null);
      io.opentelemetry.sdk.metrics.data.MetricData cpu =
          metricData.stream()
              .filter(md -> md.getName().equals(BenchmarkApp.CPU_UTILIZATION_NAME))
              .findFirst()
              .orElse(null);

      if (mem != null && !mem.getData().getPoints().isEmpty()) {
        hasMemoryUsage = true;
      }
      if (cpu != null && !cpu.getData().getPoints().isEmpty()) {
        hasCpuUtilization = true;
      }

      if (opCount != null && !opCount.getData().getPoints().isEmpty()) {
        io.opentelemetry.sdk.metrics.data.PointData firstPoint =
            (io.opentelemetry.sdk.metrics.data.PointData)
                opCount.getData().getPoints().iterator().next();
        String client =
            firstPoint
                .getAttributes()
                .get(io.opentelemetry.api.common.AttributeKey.stringKey("client"));
        String benchmarkType =
            firstPoint
                .getAttributes()
                .get(io.opentelemetry.api.common.AttributeKey.stringKey("benchmark_type"));

        if ("java-client".equals(client) && "point-select".equals(benchmarkType)) {
          verifiedAttributes = true;
        }
      }

      if (verifiedAttributes && hasMemoryUsage && hasCpuUtilization) {
        hasMetrics = true;
        break;
      }
      Thread.sleep(100);
    }

    assertTrue("Should have collected and verified operation count attributes", verifiedAttributes);
    assertTrue("Should have collected memory usage metric", hasMemoryUsage);
    assertTrue("Should have collected CPU utilization metric", hasCpuUtilization);
    assertTrue("Should have verified all telemetry metrics correctly", hasMetrics);

    thread.interrupt();
    thread.join(5000);
    assertNoErrors();
  }

  @Test
  public void testSdkMetricsDropped() {
    SimpleMetricReader reader = new SimpleMetricReader();
    SdkMeterProvider provider =
        SdkMeterProvider.builder()
            .registerMetricReader(reader)
            .registerView(
                InstrumentSelector.builder().setName("otel.sdk.*").build(),
                View.builder().setAggregation(Aggregation.drop()).build())
            .build();
    Meter meter = provider.get("io.opentelemetry.sdk.metrics");
    meter.histogramBuilder("otel.sdk.metric_reader.collection.duration").build().record(10.0);
    assertTrue(
        "otel.sdk.* metrics should be dropped by the view configuration",
        reader.collectAllMetrics().isEmpty());
  }

  @Test
  public void testNormalizeHost() {
    assertNull(BenchmarkApp.normalizeHost(null));
    assertEquals("", BenchmarkApp.normalizeHost(""));
    assertEquals("http://localhost:9010", BenchmarkApp.normalizeHost("http://localhost:9010"));
    assertEquals("http://localhost:9010", BenchmarkApp.normalizeHost("localhost:9010"));
    assertEquals("http://127.0.0.1:9010", BenchmarkApp.normalizeHost("127.0.0.1:9010"));
    assertEquals("http://[::1]:9010", BenchmarkApp.normalizeHost("[::1]:9010"));
    assertEquals(
        "https://staging-wrenchworks.sandbox.googleapis.com",
        BenchmarkApp.normalizeHost("staging-wrenchworks.sandbox.googleapis.com"));
    assertEquals(
        "https://staging-wrenchworks.sandbox.googleapis.com",
        BenchmarkApp.normalizeHost("https://staging-wrenchworks.sandbox.googleapis.com"));
  }

  @Test
  public void testIsPlaintextHost() {
    assertFalse(BenchmarkApp.isPlaintextHost(null));
    assertFalse(BenchmarkApp.isPlaintextHost(""));
    assertTrue(BenchmarkApp.isPlaintextHost("http://localhost:9010"));
    assertTrue(BenchmarkApp.isPlaintextHost("localhost:9010"));
    assertTrue(BenchmarkApp.isPlaintextHost("127.0.0.1:9010"));
    assertTrue(BenchmarkApp.isPlaintextHost("[::1]:9010"));
    assertTrue(BenchmarkApp.isPlaintextHost("http://emulator:9010"));
    assertFalse(BenchmarkApp.isPlaintextHost("staging-wrenchworks.sandbox.googleapis.com"));
    assertFalse(BenchmarkApp.isPlaintextHost("https://staging-wrenchworks.sandbox.googleapis.com"));
  }

  @Test
  public void testCreateSpannerOptionsBuilderForEmulatorHost() {
    SpannerOptions options =
        BenchmarkApp.createSpannerOptionsBuilder("my-project", "localhost:9010").build();
    assertEquals("http://localhost:9010", options.getHost());
    assertEquals(NoCredentials.getInstance(), options.getCredentials());
    assertNotNull(options.getChannelConfigurator());
  }

  @Test
  public void testCreateSpannerOptionsBuilderForNonEmulatorHost() {
    GoogleCredentials testCredentials =
        GoogleCredentials.create(new AccessToken("test-token", null));
    SpannerOptions options =
        BenchmarkApp.createSpannerOptionsBuilder(
                "my-project", "staging-wrenchworks.sandbox.googleapis.com")
            .setCredentials(testCredentials)
            .build();
    assertEquals("https://staging-wrenchworks.sandbox.googleapis.com", options.getHost());
    assertEquals(testCredentials, options.getCredentials());
    assertNull(options.getChannelConfigurator());
  }

  @Test
  public void testEnableLocalReadYourWritesIfConfigured() {
    SpannerOptions.Builder builder = SpannerOptions.newBuilder().setProjectId("my-project");
    // Disabled / unset should be a no-op on any Spanner client version.
    BenchmarkApp.enableLocalReadYourWritesIfConfigured(builder, null);
    BenchmarkApp.enableLocalReadYourWritesIfConfigured(builder, "false");

    // When enabled, should either succeed (if client supports it) or fail fast with clear error.
    try {
      SpannerOptions.Builder.class.getMethod("enableLocalReadYourWrites");
      BenchmarkApp.enableLocalReadYourWritesIfConfigured(builder, "true");
    } catch (NoSuchMethodException expectedOnOlderClients) {
      IllegalStateException ex =
          assertThrows(
              IllegalStateException.class,
              () -> BenchmarkApp.enableLocalReadYourWritesIfConfigured(builder, "true"));
      assertTrue(ex.getMessage().contains("enableLocalReadYourWrites"));
    }
  }
}
