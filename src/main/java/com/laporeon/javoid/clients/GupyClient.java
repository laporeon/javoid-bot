package com.laporeon.javoid.clients;

import com.laporeon.javoid.exceptions.GupyException;
import net.dv8tion.jda.api.utils.data.DataArray;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class GupyClient {
    private static final Logger log = LoggerFactory.getLogger(GupyClient.class);
    private static final URI MCP_URL = URI.create("https://candidates.mcp.api.gupy.io/mcp");
    private static final HttpClient HTTP = HttpClient.newBuilder()
                                                     .connectTimeout(Duration.ofSeconds(10))
                                                     .build();

    public record Job(String name, String url, String city, String state, String workplaceType, String type,
                  String publishedDate) {
    }

    private GupyClient() {
    }

    public static CompletableFuture<List<Job>> searchJobs(Map<String, Object> arguments) {
        DataObject args = DataObject.empty();
        arguments.forEach(args::put);

        DataObject body = DataObject.empty()
                .put("jsonrpc", "2.0")
                .put("id", 1)
                .put("method", "tools/call")
                .put("params", DataObject.empty()
                        .put("name", "search_jobs")
                        .put("arguments", args));

        HttpRequest request = HttpRequest.newBuilder(MCP_URL)
                                         .timeout(Duration.ofSeconds(30))
                                         .header("Content-Type", "application/json")
                                         .header("Accept", "application/json, text/event-stream")
                                         .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                                         .build();

        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                   .thenApply(response -> parse(response, arguments));
    }

    private static List<Job> parse(HttpResponse<String> response, Map<String, Object> arguments) {
        if (response.statusCode() != 200) {
            log.error("Gupy MCP returned HTTP {} | arguments={} | body={}",
                    response.statusCode(), arguments, response.body());
            throw new GupyException("Gupy MCP returned HTTP " + response.statusCode());
        }

        try {
            DataObject rpc = DataObject.fromJson(extractJson(response.body()));

            if (rpc.hasKey("error")) {
                log.error("Gupy MCP returned a JSON-RPC error | arguments={} | error={}", arguments, rpc.getObject("error"));
                throw new GupyException("Gupy MCP returned a JSON-RPC error");
            }

            DataObject result = rpc.getObject("result");
            String text = result.getArray("content").getObject(0).getString("text", "");

            if (result.getBoolean("isError", false)) {
                log.error("Gupy MCP tool call failed | arguments={} | message={}", arguments, text);
                throw new GupyException("Gupy MCP tool call failed");
            }

            DataArray data = DataObject.fromJson(text).getObject("data").getArray("data");
            List<Job> jobs = new ArrayList<>();
            for (int i = 0; i < data.length(); i++) {
                DataObject job = data.getObject(i);
                jobs.add(new Job(
                        job.getString("name", ""),
                        job.getString("jobUrl", null),
                        job.getString("city", null),
                        job.getString("state", null),
                        job.getString("workplaceType", null),
                        job.getString("type", null),
                        job.getString("publishedDate", null)));
            }
            return jobs;
        } catch (GupyException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("Failed to parse Gupy MCP response | arguments={} | body={}", arguments, response.body(), e);
            throw new GupyException("Failed to parse Gupy MCP response", e);
        }
    }

    private static String extractJson(String body) {
        for (String line : body.split("\\R")) {
            if (line.startsWith("data:")) {
                return line.substring("data:".length()).trim();
            }
        }
        return body.trim();
    }
}
