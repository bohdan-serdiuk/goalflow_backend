package com.goalflow.tracker.controller;

import com.goalflow.tracker.dto.ApiResponse;
import com.goalflow.tracker.dto.AuthResponse;
import com.goalflow.tracker.dto.LoginRequest;
import com.goalflow.tracker.dto.RegisterRequest;
import com.goalflow.tracker.dto.UserResponse;
import com.goalflow.tracker.security.AuthCookieFactory;
import com.goalflow.tracker.security.AuthUser;
import com.goalflow.tracker.service.AuthResult;
import com.goalflow.tracker.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Автентифікація", description = "Реєстрація, вхід, оновлення токенів, профіль і вихід")
public class AuthController {

    private final AuthService authService;
    private final AuthCookieFactory cookies;

    public AuthController(AuthService authService, AuthCookieFactory cookies) {
        this.authService = authService;
        this.cookies = cookies;
    }

    @PostMapping("/register")
    @SecurityRequirements
    @Operation(summary = "Реєстрація та автоматичний вхід",
            description = "Створює обліковий запис, повертає токен доступу в тілі відповіді й встановлює "
                    + "httpOnly-cookie access_token та refresh_token.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Обліковий запис створено"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Некоректні дані (див. поле errors)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Електронна пошта або ім’я користувача вже зайняті")
    })
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return authenticated(HttpStatus.CREATED, authService.register(request), "Обліковий запис успішно створено");
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Вхід",
            description = "Встановлює httpOnly-cookie з токенами й повертає токен доступу, який можна вставити "
                    + "у вікно Authorize у Swagger UI.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Вхід виконано"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Не вказано електронну пошту або пароль"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Невірна електронна пошта або пароль")
    })
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return authenticated(HttpStatus.OK, authService.login(request), "Вхід виконано успішно");
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    @Operation(summary = "Оновлення токенів за cookie refresh_token",
            description = "Тіло запиту не потрібне: токен оновлення береться з httpOnly-cookie refresh_token. "
                    + "Повертає новий токен доступу й замінює обидва cookie.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Токени оновлено"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Токен оновлення відсутній, недійсний або прострочений")
    })
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @Parameter(hidden = true)
            @CookieValue(name = AuthCookieFactory.REFRESH_COOKIE, required = false) String refreshToken) {
        return authenticated(HttpStatus.OK, authService.refresh(refreshToken), "Токен оновлено");
    }

    @GetMapping("/me")
    @Operation(summary = "Профіль поточного користувача",
            description = "Потрібен токен доступу (заголовок Authorization: Bearer або cookie access_token).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Профіль користувача"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Користувач не автентифікований"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Користувача не знайдено")
    })
    public ApiResponse<UserResponse> me(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser user) {
        return ApiResponse.ok(authService.getProfile(user.id()));
    }

    @PostMapping("/logout")
    @SecurityRequirements
    @Operation(summary = "Вихід (очищення cookie з токенами)",
            description = "Видаляє httpOnly-cookie. Токен доступу, виданий раніше, діє до завершення свого терміну, "
                    + "оскільки JWT не зберігається на сервері.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Вихід виконано")
    })
    public ResponseEntity<ApiResponse<Void>> logout() {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.clearAccessCookie().toString())
                .header(HttpHeaders.SET_COOKIE, cookies.clearRefreshCookie().toString())
                .body(ApiResponse.message("Вихід виконано успішно"));
    }

    private ResponseEntity<ApiResponse<AuthResponse>> authenticated(HttpStatus status, AuthResult result, String message) {
        AuthResponse body = new AuthResponse(result.user(), result.accessToken());
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, cookies.accessCookie(result.accessToken()).toString())
                .header(HttpHeaders.SET_COOKIE, cookies.refreshCookie(result.refreshToken()).toString())
                .body(ApiResponse.ok(body, message));
    }
}
