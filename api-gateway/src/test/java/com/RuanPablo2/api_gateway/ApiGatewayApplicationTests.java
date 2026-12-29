package com.RuanPablo2.api_gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
		webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = "cors.origins=https://site.example")
class ApiGatewayApplicationTests {

	private static final HttpServer ticketService = startTicketService();

	@LocalServerPort
	private int port;

	@DynamicPropertySource
	static void ticketServiceUrl(DynamicPropertyRegistry registry) {
		registry.add("TICKET_SERVICE_URL", () -> "http://localhost:" + ticketService.getAddress().getPort());
	}

	@AfterAll
	static void stopTicketService() {
		ticketService.stop(0);
	}

	@Test
	@DisplayName("Should forward the path, the query and the status of the ticket service")
	void shouldForwardRequests() throws Exception {
		HttpResponse<String> response = get("https://site.example");

		assertEquals(418, response.statusCode());
		assertEquals("/api/tickets?page=1", response.body());
		assertEquals("https://site.example", response.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());
	}

	@Test
	@DisplayName("Should reject other origins")
	void shouldRejectOtherOrigins() throws Exception {
		assertEquals(403, get("https://other.example").statusCode());
	}

	private HttpResponse<String> get(String origin) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/tickets?page=1"))
				.header("Origin", origin)
				.build();
		try (HttpClient client = HttpClient.newHttpClient()) {
			return client.send(request, HttpResponse.BodyHandlers.ofString());
		}
	}

	private static HttpServer startTicketService() {
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
			server.createContext("/", exchange -> {
				byte[] body = exchange.getRequestURI().toString().getBytes();
				exchange.sendResponseHeaders(418, body.length);
				exchange.getResponseBody().write(body);
				exchange.close();
			});
			server.start();
			return server;
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
