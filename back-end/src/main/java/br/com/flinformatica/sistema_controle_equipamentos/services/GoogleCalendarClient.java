package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.net.URI;
import java.net.http.HttpClient;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.HashMap;
import java.nio.charset.StandardCharsets;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Component
public class GoogleCalendarClient {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final RestClient http;
    private final SecureRandom random = new SecureRandom();

    @Value("${GOOGLE_CALENDAR_ID:}")
    private String calendar;
    @Value("${GOOGLE_OAUTH_CLIENT_ID:}")
    private String clientId;
    @Value("${GOOGLE_OAUTH_CLIENT_SECRET:}")
    private String clientSecret;
    @Value("${GOOGLE_OAUTH_REDIRECT_URI:http://localhost:4200/api/agendamento/google/callback}")
    private String redirect;
    @Value("${GOOGLE_TOKEN_KEY:}")
    private String key;

    private Tokens tokens;

    public GoogleCalendarClient(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(4));
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    public boolean configured() {
        try {
            return !calendar.isBlank() && !"primary".equalsIgnoreCase(calendar)
                    && calendar.length() <= 255 && !clientId.isBlank() && !clientSecret.isBlank()
                    && Base64.getDecoder().decode(key).length == 32;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public URI authorizationUrl(String state, String challenge) {
        return UriComponentsBuilder.fromUriString("https://accounts.google.com/o/oauth2/v2/auth")
                .queryParam("client_id", clientId)
                .queryParam("redirect_uri", redirect)
                .queryParam("response_type", "code")
                .queryParam("scope", "https://www.googleapis.com/auth/calendar.events")
                .queryParam("access_type", "offline")
                .queryParam("prompt", "consent select_account")
                .queryParam("state", state)
                .queryParam("code_challenge", challenge)
                .queryParam("code_challenge_method", "S256")
                .build().encode().toUri();
    }

    public synchronized void connect(String code, String verifier) {
        requireSameCalendar();
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "authorization_code");
        form.add("redirect_uri", redirect);
        form.add("code", code);
        form.add("code_verifier", verifier);
        Tokens candidate = exchange(form, null);
        JsonNode events = http.get().uri(eventsUri(null, null, null))
                .headers(headers -> headers.setBearerAuth(candidate.access()))
                .retrieve().body(JsonNode.class);
        if (events == null || !List.of("owner", "writer").contains(events.path("accessRole").asText())) {
            throw new IllegalStateException("Google Calendar requires write access");
        }
        save(candidate);
    }

    public boolean connected() {
        return configured() && Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM agenda_google_conexao WHERE id = 1 AND calendario = ?)",
                Boolean.class, calendar));
    }

    private void requireSameCalendar() {
        if (!configured() || Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM agenda_google_conexao WHERE id = 1 AND calendario <> ?)",
                Boolean.class, calendar))) {
            throw new IllegalStateException("Invalid Google Calendar configuration");
        }
    }

    public JsonNode list(String page, String cursor) {
        return request(org.springframework.http.HttpMethod.GET, eventsUri(null, page, cursor), null);
    }

    public void upsert(String id, ObjectNode event) {
        ObjectNode update = event.deepCopy();
        update.remove("id");
        try {
            request(org.springframework.http.HttpMethod.PATCH, eventsUri(id, null, null), update);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() != 404) {
                throw e;
            }
            try {
                if (event.path("colorId").isNull()) {
                    event.remove("colorId");
                }
                for (String field : List.of("start", "end")) {
                    ObjectNode date = (ObjectNode) event.get(field);
                    date.remove(List.of("date", "dateTime", "timeZone").stream()
                            .filter(name -> date.path(name).isNull()).toList());
                }
                request(org.springframework.http.HttpMethod.POST, eventsUri(null, null, null), event);
            } catch (RestClientResponseException conflict) {
                if (conflict.getStatusCode().value() != 409) {
                    throw conflict;
                }
                request(org.springframework.http.HttpMethod.PATCH, eventsUri(id, null, null), update);
            }
        }
    }

    public void delete(String id) {
        try {
            request(org.springframework.http.HttpMethod.DELETE, eventsUri(id, null, null), null);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() != 404 && e.getStatusCode().value() != 410) {
                throw e;
            }
        }
    }

    private URI eventsUri(String id, String page, String cursor) {
        var variables = new HashMap<String, String>();
        variables.put("calendar", calendar);
        var builder = UriComponentsBuilder.fromUriString("https://www.googleapis.com/calendar/v3")
                .pathSegment("calendars", "{calendar}", "events");
        if (id != null) {
            builder.pathSegment("{id}");
            variables.put("id", id);
        }
        if (page != null) {
            builder.queryParam("pageToken", "{page}");
            variables.put("page", page);
        }
        if (cursor != null) {
            builder.queryParam("syncToken", "{cursor}");
            variables.put("cursor", cursor);
        }
        return builder.encode().buildAndExpand(variables).toUri();
    }

    private JsonNode request(org.springframework.http.HttpMethod method, URI uri, JsonNode body) {
        String access = accessToken(false);
        try {
            return send(method, uri, body, access);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() != 401) {
                throw e;
            }
            return send(method, uri, body, accessToken(true));
        }
    }

    private JsonNode send(org.springframework.http.HttpMethod method, URI uri, JsonNode body, String access) {
        var request = http.method(method).uri(uri).headers(headers -> headers.setBearerAuth(access));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return request.retrieve().body(JsonNode.class);
    }

    private synchronized String accessToken(boolean force) {
        if (tokens == null) {
            String encrypted = jdbc.queryForObject(
                    "SELECT tokens FROM agenda_google_conexao WHERE id = 1 AND calendario = ?", String.class, calendar);
            try {
                tokens = json.readValue(decrypt(encrypted), Tokens.class);
            } catch (java.io.IOException | GeneralSecurityException e) {
                throw new IllegalStateException("Could not read Google Calendar credentials");
            }
        }
        if (force || Instant.now().plusSeconds(60).getEpochSecond() >= tokens.expiresAt()) {
            var form = new LinkedMultiValueMap<String, String>();
            form.add("grant_type", "refresh_token");
            form.add("refresh_token", tokens.refresh());
            save(exchange(form, tokens.refresh()));
        }
        return tokens.access();
    }

    private Tokens exchange(LinkedMultiValueMap<String, String> form, String previousRefresh) {
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        JsonNode result = http.post().uri("https://oauth2.googleapis.com/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                .retrieve().body(JsonNode.class);
        if (result == null) {
            throw new IllegalStateException("Missing Google OAuth response");
        }
        String refresh = result.path("refresh_token").asText(previousRefresh);
        String access = result.path("access_token").asText();
        long expires = result.path("expires_in").asLong();
        if (refresh == null || refresh.isBlank() || access.isBlank() || expires <= 0) {
            throw new IllegalStateException("Missing Google OAuth credentials");
        }
        return new Tokens(access, refresh, Instant.now().getEpochSecond() + expires);
    }

    private void save(Tokens value) {
        try {
            String encrypted = encrypt(value);
            jdbc.update("""
                    INSERT INTO agenda_google_conexao(id, calendario, tokens) VALUES (1, ?, ?)
                    ON DUPLICATE KEY UPDATE tokens = ?
                    """, calendar, encrypted, encrypted);
        } catch (java.io.IOException | GeneralSecurityException e) {
            throw new IllegalStateException("Could not persist Google Calendar credentials");
        }
        tokens = value;
    }

    private String encrypt(Tokens value) throws java.io.IOException, GeneralSecurityException {
        byte[] iv = new byte[12];
        random.nextBytes(iv);
        Cipher cipher = cipher(Cipher.ENCRYPT_MODE, iv);
        return Base64.getEncoder().encodeToString(iv) + "."
                + Base64.getEncoder().encodeToString(cipher.doFinal(json.writeValueAsBytes(value)));
    }

    private byte[] decrypt(String value) throws GeneralSecurityException {
        String[] parts = value.split("[.]", 2);
        return cipher(Cipher.DECRYPT_MODE, Base64.getDecoder().decode(parts[0]))
                .doFinal(Base64.getDecoder().decode(parts[1]));
    }

    private Cipher cipher(int mode, byte[] iv) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, new SecretKeySpec(Base64.getDecoder().decode(key), "AES"), new GCMParameterSpec(128, iv));
        cipher.updateAAD(calendar.getBytes(StandardCharsets.UTF_8));
        return cipher;
    }

    private record Tokens(String access, String refresh, long expiresAt) {}
}
