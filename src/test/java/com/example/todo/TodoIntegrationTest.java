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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class TodoIntegrationTest {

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
