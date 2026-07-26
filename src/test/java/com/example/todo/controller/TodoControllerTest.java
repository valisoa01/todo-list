package com.example.todo.controller;

import com.example.todo.exception.TodoNotFoundException;
import com.example.todo.rest.TodoDto;
import com.example.todo.service.TodoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TodoController.class)
class TodoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private TodoService todoService;

    private TodoDto sampleDto(UUID id) {
        OffsetDateTime now = OffsetDateTime.now();
        return new TodoDto(id, "Learn Spring Boot", "Complete OpenAPI documentation", false, now, now);
    }

    @Test
    void getAllTodos_returns200AndList() throws Exception {
        TodoDto dto = sampleDto(UUID.randomUUID());
        when(todoService.getAllTodos()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/v1/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Learn Spring Boot"));
    }

    @Test
    void getTodoById_whenFound_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(todoService.getTodoById(id)).thenReturn(sampleDto(id));

        mockMvc.perform(get("/api/v1/todos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void getTodoById_whenNotFound_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(todoService.getTodoById(id)).thenThrow(new TodoNotFoundException(id));

        mockMvc.perform(get("/api/v1/todos/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getTodoById_whenIdIsNotAUuid_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/todos/{id}", "not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putTodos_returns200AndUpdatedList() throws Exception {
        UUID id = UUID.randomUUID();
        TodoDto dto = sampleDto(id);
        when(todoService.putTodos(any())).thenReturn(List.of(dto));

        mockMvc.perform(put("/api/v1/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(List.of(dto))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()));
    }
}
