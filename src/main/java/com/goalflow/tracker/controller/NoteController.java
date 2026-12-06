package com.goalflow.tracker.controller;

import com.goalflow.tracker.dto.ApiResponse;
import com.goalflow.tracker.dto.CreateNoteRequest;
import com.goalflow.tracker.dto.NoteResponse;
import com.goalflow.tracker.dto.UpdateNoteRequest;
import com.goalflow.tracker.security.AuthUser;
import com.goalflow.tracker.service.NoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notes")
@Tag(name = "Нотатки", description = "Приватні нотатки до цілей")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping
    @Operation(summary = "Список моїх нотаток",
            description = "Від найновіших; за потреби лише нотатки однієї цілі (параметр goalId).")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Список нотаток")
    public ApiResponse<List<NoteResponse>> getAll(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                                  @Parameter(description = "Показати лише нотатки цієї цілі (необов’язково)", example = "12")
                                                  @RequestParam(required = false) Long goalId) {
        return ApiResponse.ok(noteService.findAll(user.id(), goalId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Створити нотатку до моєї цілі",
            description = "Ціль має належати поточному користувачеві, інакше повертається 404.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Нотатку створено")
    public ApiResponse<NoteResponse> create(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                            @Valid @RequestBody CreateNoteRequest request) {
        return ApiResponse.ok(noteService.create(user.id(), request), "Нотатку створено");
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Частково оновити нотатку",
            description = "Передавайте лише поля, які треба змінити. null у content очищає текст.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Нотатку оновлено")
    public ApiResponse<NoteResponse> update(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                            @Parameter(description = "Ідентифікатор нотатки", example = "7")
                                            @PathVariable Long id,
                                            @Valid @RequestBody UpdateNoteRequest request) {
        return ApiResponse.ok(noteService.update(id, user.id(), request), "Нотатку оновлено");
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Видалити нотатку")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Нотатку видалено")
    public ApiResponse<Void> delete(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user,
                                    @Parameter(description = "Ідентифікатор нотатки", example = "7")
                                    @PathVariable Long id) {
        noteService.delete(id, user.id());
        return ApiResponse.message("Нотатку видалено");
    }
}
