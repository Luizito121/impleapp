package seguridad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class AuthUtil {

    private static final String CSRF_SESSION_KEY = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();

    private AuthUtil() {
    }

    public static boolean requireLogin(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        if (isLoggedIn(request)) {
            return true;
        }

        response.sendRedirect(request.getContextPath() + "/index.html");
        return false;
    }

    public static boolean requireCsrf(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HttpSession session = request.getSession(false);

        if (session == null) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }

        Object expected = session.getAttribute(CSRF_SESSION_KEY);
        String received = request.getParameter("csrfToken");

        if (expected instanceof String
                && received != null
                && MessageDigest.isEqual(
                        ((String) expected).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        received.getBytes(java.nio.charset.StandardCharsets.UTF_8)
                )) {
            return true;
        }

        response.sendError(HttpServletResponse.SC_FORBIDDEN);
        return false;
    }

    public static boolean isLoggedIn(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute("usuario") != null;
    }

    public static HttpSession createAuthenticatedSession(HttpServletRequest request, String usuario) {
        HttpSession current = request.getSession(false);

        if (current != null) {
            current.invalidate();
        }

        HttpSession session = request.getSession(true);
        session.setAttribute("usuario", usuario);
        return session;
    }

    public static String csrfToken(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session == null) {
            return "";
        }

        Object existing = session.getAttribute(CSRF_SESSION_KEY);

        if (existing instanceof String) {
            return (String) existing;
        }

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(CSRF_SESSION_KEY, token);
        return token;
    }

    public static String safeUrl(String value) {
        if (value == null) {
            return "";
        }

        String trimmed = value.trim();

        if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            return html(trimmed);
        }

        return "";
    }

    public static String html(Object value) {
        if (value == null) {
            return "";
        }

        String text = String.valueOf(value);
        StringBuilder escaped = new StringBuilder(text.length());

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            switch (c) {
                case '&':
                    escaped.append("&amp;");
                    break;
                case '<':
                    escaped.append("&lt;");
                    break;
                case '>':
                    escaped.append("&gt;");
                    break;
                case '"':
                    escaped.append("&quot;");
                    break;
                case '\'':
                    escaped.append("&#x27;");
                    break;
                default:
                    escaped.append(c);
                    break;
            }
        }

        return escaped.toString();
    }
}
