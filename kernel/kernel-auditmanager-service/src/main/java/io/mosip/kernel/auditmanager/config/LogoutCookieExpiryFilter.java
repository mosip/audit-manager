package io.mosip.kernel.auditmanager.config;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Library {@code /logout/user} sends the browser to Keycloak but does not expire
 * the Authorization cookie unless offline logout is on. Expire it here so the
 * next hop is the Keycloak login page, not a still-valid MOSIP session.
 */
@Component
public class LogoutCookieExpiryFilter extends OncePerRequestFilter {

	@Value("${auth.token.header:Authorization}")
	private String authCookie;

	@Value("${mosip.security.secure-cookie:true}")
	private boolean secureCookie;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String uri = request.getRequestURI();
		if (uri != null && uri.contains("/logout/user")) {
			Cookie cookie = new Cookie(authCookie, "");
			cookie.setMaxAge(0);
			cookie.setPath("/");
			cookie.setHttpOnly(true);
			cookie.setSecure(secureCookie);
			response.addCookie(cookie);
		}
		filterChain.doFilter(request, response);
	}
}
