
package pt.yunextpt.vip;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ApiClient {

    private final YuNextPTVIP plugin;
    private final HttpClient client;

    public ApiClient(YuNextPTVIP plugin) {
        this.plugin = plugin;

        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    private String getUrl(String endpoint) {
        String base = plugin.getConfig().getString("api-base", "");

        if (base.isBlank()) {
            throw new IllegalStateException("API não configurada.");
        }

        return base.replaceAll("/+$", "")
                + "/" + endpoint.replaceAll("^/+", "");
    }

    private String getToken() {
        String token = plugin.getConfig().getString("server-token", "");

        if (token.isBlank()
                || token.equals("COLOCA_O_TOKEN_NO_SERVIDOR")) {
            throw new IllegalStateException(
                    "SERVER_TOKEN não configurado no servidor."
            );
        }

        return token;
    }

    public String get(String endpoint) throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(getUrl(endpoint)))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + getToken())
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        checkResponse(response.statusCode());

        return response.body();
    }

    public String post(String endpoint, String jsonBody)
            throws Exception {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(getUrl(endpoint)))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + getToken())
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        checkResponse(response.statusCode());

        return response.body();
    }

    private void checkResponse(int statusCode) {

        if (statusCode < 200 || statusCode >= 300) {
            throw new IllegalStateException(
                    "A API respondeu com HTTP " + statusCode
            );
        }
    }
}
