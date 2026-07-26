package com.example.todo;

import com.example.todo.repository.TodoRepository;
import com.example.todo.rest.TodoDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// @SpringBootTest démarre TOUT le contexte Spring (contrôleur, service, repository, vraie base)
// @Testcontainers gère le cycle de vie du conteneur Docker pour la durée de la classe de test
// @AutoConfigureTestRestTemplate est requis depuis Spring Boot 4 pour injecter TestRestTemplate
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class TodoIntegrationTest {

    // Un vrai conteneur Postgres, démarré une seule fois pour toute la classe de test.
    // @ServiceConnection dit à Spring Boot "connecte le datasource à CE conteneur" automatiquement,
    // sans avoir à écrire de @DynamicPropertySource pour DB_URL/DB_USERNAME/DB_PASSWORD à la main.
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private TodoRepository todoRepository;

    @Test
    void putTodo_persistsToRealDatabaseAndIsReadableByGet() {
        UUID id = UUID.randomUUID();
        TodoDto dto = new TodoDto(id, "Integration test todo", "Created by Testcontainers", false, null, null);

        ResponseEntity<TodoDto[]> putResponse = restTemplate.exchange(
                "/api/v1/todos", HttpMethod.PUT, new HttpEntity<>(List.of(dto)), TodoDto[].class);

        assertThat(putResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Vérifie directement dans la vraie base, pas juste la réponse HTTP
        assertThat(todoRepository.findById(id)).isPresent();

        ResponseEntity<TodoDto> getResponse =
                restTemplate.getForEntity("/api/v1/todos/" + id, TodoDto.class);

        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody().title()).isEqualTo("Integration test todo");
    }

    @Test
    void getUnknownId_returns404FromRealGlobalExceptionHandler() {
        ResponseEntity<String> response =
                restTemplate.getForEntity("/api/v1/todos/" + UUID.randomUUID(), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
