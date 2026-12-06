package com.goalflow.tracker.security;

import com.goalflow.tracker.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthCookieFactoryTest {

    private AuthCookieFactory factory(boolean secure, String sameSite) {
        JwtService jwtService = mock(JwtService.class);
        when(jwtService.accessExpiration()).thenReturn(Duration.ofDays(7));
        when(jwtService.refreshExpiration()).thenReturn(Duration.ofDays(30));
        AppProperties properties = new AppProperties("Europe/Kyiv", null,
                new AppProperties.Cookie(secure, sameSite), null);
        return new AuthCookieFactory(properties, jwtService);
    }

    @Test
    void cookiesAreHttpOnlyAndTheRefreshCookieIsLimitedToTheAuthPath() {
        AuthCookieFactory factory = factory(true, "None");

        ResponseCookie access = factory.accessCookie("access-token");
        ResponseCookie refresh = factory.refreshCookie("refresh-token");

        assertThat(access.isHttpOnly()).isTrue();
        assertThat(access.isSecure()).isTrue();
        assertThat(access.getPath()).isEqualTo("/");
        assertThat(access.getMaxAge()).isEqualTo(Duration.ofDays(7));
        assertThat(refresh.isHttpOnly()).isTrue();
        assertThat(refresh.getPath()).isEqualTo("/api/v1/auth");
        assertThat(refresh.getMaxAge()).isEqualTo(Duration.ofDays(30));
    }

    @Test
    void clearingCookiesExpiresThemImmediately() {
        AuthCookieFactory factory = factory(false, "Lax");

        assertThat(factory.clearAccessCookie().getMaxAge()).isEqualTo(Duration.ZERO);
        assertThat(factory.clearRefreshCookie().getMaxAge()).isEqualTo(Duration.ZERO);
        assertThat(factory.clearRefreshCookie().getPath()).isEqualTo("/api/v1/auth");
    }

    @Test
    void sameSiteNoneWithoutSecureFailsAtStartup() {
        assertThatThrownBy(() -> factory(false, "None"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("COOKIE_SECURE");
    }

    @Test
    void unknownSameSiteValueFailsAtStartup() {
        assertThatThrownBy(() -> factory(false, "Sometimes"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("COOKIE_SAME_SITE");
    }
}
