package dev.manoj.jirato.pr.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Simple REST client for communicating with the Jira-to-PR backend API.
 */
public class RestClient {

    private final String baseUrl;

    public RestClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /**
     * Send a POST request with JSON body and return the response body.
     */
    public String post(String path, String jsonBody) {
        try {
            HttpURLConnection conn = connect("POST", path);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            if (jsonBody != null) {
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
                }
            }

            return readResponse(conn);
        } catch (IOException e) {
            throw new RuntimeException("POST request failed: " + e.getMessage(), e);
        }
    }

    /**
     * Send a POST request with no body and return the response body.
     */
    public String post(String path) {
        return post(path, null);
    }

    /**
     * Send a GET request and return the response body.
     */
    public String get(String path) {
        try {
            HttpURLConnection conn = connect("GET", path);
            return readResponse(conn);
        } catch (IOException e) {
            throw new RuntimeException("GET request failed: " + e.getMessage(), e);
        }
    }

    /**
     * Send a GET request and save the response to a file.
     */
    public void getToFile(String path, String filePath) {
        try {
            HttpURLConnection conn = connect("GET", path);
            int status = conn.getResponseCode();
            if (status >= 400) {
                throw new RuntimeException("Server returned error: " + status + " " + conn.getResponseMessage());
            }
            java.nio.file.Files.writeString(java.nio.file.Paths.get(filePath), readBody(conn.getInputStream()));
        } catch (IOException e) {
            throw new RuntimeException("GET to file failed: " + e.getMessage(), e);
        }
    }

    private HttpURLConnection connect(String method, String path) throws IOException {
        URL url = URI.create(baseUrl + path).toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(10_000);
        conn.setReadTimeout(30_000);

        int status = conn.getResponseCode();
        if (status >= 400) {
            String errorBody = readBody(conn.getErrorStream());
            throw new RuntimeException(
                "Server returned error: " + status + " " + conn.getResponseMessage() +
                (errorBody.isEmpty() ? "" : " - " + errorBody)
            );
        }
        return conn;
    }

    private String readResponse(HttpURLConnection conn) throws IOException {
        return readBody(conn.getInputStream());
    }

    private String readBody(java.io.InputStream is) throws IOException {
        if (is == null) {
            return "";
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        }
    }
}
