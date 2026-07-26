package com.example.todo.service;

import com.example.todo.exception.TodoNotFoundException;
import com.example.todo.mapper.TodoMapper;
import com.example.todo.model.Todo;
import com.example.todo.repository.TodoRepository;
import com.example.todo.rest.TodoDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TodoServiceImplTest {

    @Mock
    private TodoRepository todoRepository;

    private final TodoMapper todoMapper = new TodoMapper();

    private TodoServiceImpl todoService;

    @BeforeEach
    void setUp() {
        todoService = new TodoServiceImpl(todoRepository, todoMapper);
    }

    private Todo sampleEntity(UUID id) {
        OffsetDateTime now = OffsetDateTime.now();
        return Todo.builder()
                .id(id)
                .title("Learn Spring Boot")
                .description("Complete OpenAPI documentation")
                .completed(false)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    @Test
    void getAllTodos_returnsMappedList() {
        Todo entity = sampleEntity(UUID.randomUUID());
        when(todoRepository.findAll()).thenReturn(List.of(entity));

        List<TodoDto> result = todoService.getAllTodos();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(entity.getId());
        assertThat(result.get(0).title()).isEqualTo(entity.getTitle());
    }

    @Test
    void getTodoById_whenFound_returnsDto() {
        UUID id = UUID.randomUUID();
        when(todoRepository.findById(id)).thenReturn(Optional.of(sampleEntity(id)));

        TodoDto result = todoService.getTodoById(id);

        assertThat(result.id()).isEqualTo(id);
    }

    @Test
    void getTodoById_whenNotFound_throwsTodoNotFoundException() {
        UUID id = UUID.randomUUID();
        when(todoRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.getTodoById(id))
                .isInstanceOf(TodoNotFoundException.class);
    }

    @Test
    void putTodos_withUnknownId_createsNewEntity() {
        UUID id = UUID.randomUUID();
        TodoDto dto = new TodoDto(id, "New task", "desc", false, null, null);

        when(todoRepository.findById(id)).thenReturn(Optional.empty());
        when(todoRepository.save(any(Todo.class))).thenAnswer(invocation -> invocation.getArgument(0));

        List<TodoDto> result = todoService.putTodos(List.of(dto));

        ArgumentCaptor<Todo> captor = ArgumentCaptor.forClass(Todo.class);
        verify(todoRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(id);
        assertThat(captor.getValue().getTitle()).isEqualTo("New task");
        assertThat(result).hasSize(1);
    }

    @Test
    void putTodos_withExistingId_updatesEntityInPlace() {
        UUID id = UUID.randomUUID();
        Todo existing = sampleEntity(id);
        TodoDto dto = new TodoDto(id, "Updated title", "Updated desc", true, null, null);

        when(todoRepository.findById(id)).thenReturn(Optional.of(existing));
        when(todoRepository.save(any(Todo.class))).thenAnswer(invocation -> invocation.getArgument(0));

        todoService.putTodos(List.of(dto));

        ArgumentCaptor<Todo> captor = ArgumentCaptor.forClass(Todo.class);
        verify(todoRepository).save(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("Updated title");
        assertThat(captor.getValue().isCompleted()).isTrue();
    }
}
