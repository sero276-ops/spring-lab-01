package kz.iitu.springlab.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Testcontainers
@AutoConfigureRestTestClient
class BookApiIntegrationTest {

    @Container          // static: one container for the whole class, not one per test
    @ServiceConnection  // writes spring.datasource.url / username / password for us
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    RestTestClient client;

    @Autowired
    JdbcTemplate jdbc;

    @Value("${local.server.port}")
    int port;

    @Test
    void adminCreatesABookThenAUserReadsItBack() throws Exception {
        Session admin = login("admin", "admin123");
        client.post().uri("/api/books")
                .header(HttpHeaders.COOKIE, admin.cookie())
                .header("X-CSRF-TOKEN", admin.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"title": "Dune", "author": "Frank Herbert", "year": 1965}
                        """)
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().exists(HttpHeaders.LOCATION)
                .expectBody()
                .jsonPath("$.id").isNotEmpty()
                .jsonPath("$.available").isEqualTo(true);

        Session user = login("user", "user123");
        client.get().uri("/api/books/available?author=Frank Herbert")
                .header(HttpHeaders.COOKIE, user.cookie())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].title").isEqualTo("Dune")
                .jsonPath("$.length()").isEqualTo(1);
    }

    @Test
    void anOrdinaryUserCannotCreateABook() throws Exception {
        Session user = login("user", "user123");
        client.post().uri("/api/books")
                .header(HttpHeaders.COOKIE, user.cookie())
                .header("X-CSRF-TOKEN", user.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"title": "Forbidden", "author": "Nobody", "year": 2000}
                        """)
                .exchange()
                .expectStatus().isForbidden();

        Integer rows = jdbc.queryForObject("select count(*) from books where title = 'Forbidden'", Integer.class);
        assertThat(rows).isZero();
    }

    @Test
    void flywayMigratedARealPostgreSqlDatabase() {
        String version = jdbc.queryForObject("select version()", String.class);
        Integer applied = jdbc.queryForObject(
                "select count(*) from flyway_schema_history where version is not null and success", Integer.class);
        Integer seededBooks = jdbc.queryForObject(
                "select count(*) from books where author in ('Joshua Bloch', 'Robert Martin', 'Craig Walls')",
                Integer.class);

        assertThat(version).startsWith("PostgreSQL 17");
        assertThat(applied).isEqualTo(7);       // V1 .. V7 (lab 13 added the loans)
        assertThat(seededBooks).isEqualTo(3);   // the seed rows of V6
    }

    // ---- logging in through the real form login of lab 10 ----

    private record Session(String cookie, String csrf) { }

    private Session login(String username, String password) throws Exception {
        CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        HttpClient http = HttpClient.newBuilder()
                .cookieHandler(cookies)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        String base = "http://localhost:" + port;

        String token = csrfTokenOf(http.send(HttpRequest.newBuilder(URI.create(base + "/login")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).body());

        String form = "username=" + encode(username) + "&password=" + encode(password) + "&_csrf=" + encode(token);
        HttpResponse<Void> loggedIn = http.send(HttpRequest.newBuilder(URI.create(base + "/login"))
                        .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                        .POST(HttpRequest.BodyPublishers.ofString(form))
                        .build(),
                HttpResponse.BodyHandlers.discarding());
        assertThat(loggedIn.statusCode()).isEqualTo(302);
        assertThat(loggedIn.headers().firstValue(HttpHeaders.LOCATION).orElse("")).doesNotContain("error");

        // the CSRF token is replaced at login, so read the new one from a page of the new session
        String newToken = csrfTokenOf(http.send(HttpRequest.newBuilder(URI.create(base + "/login")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).body());
        String sessionCookie = cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals("JSESSIONID"))
                .map(HttpCookie::toString)
                .findFirst()
                .orElseThrow();
        return new Session(sessionCookie, newToken);
    }

    private static String csrfTokenOf(String html) {
        Matcher matcher = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(html);
        assertThat(matcher.find()).as("the page contains the hidden _csrf field").isTrue();
        return matcher.group(1);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
