package sumset.web.interceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.web.servlet.HandlerInterceptor;

// CSRFへの備えのインターセプタ。
// POSTの時に、セッションのCSRFトークンとフォームから送られてきた値を比べる。
public class CsrfInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
        HttpServletRequest request,
        HttpServletResponse response,
        Object handler
    ) throws IOException {
        // POSTの時だけ検査する
        if ("POST".equals(request.getMethod())) {
            // セッションのCSRFトークンと、フォームの値（_csrf）を取り出す
            HttpSession session = request.getSession(false);
            String token = null;
            if (session != null) {
                token = (String) session.getAttribute("csrfToken");
            }
            String sent = request.getParameter("_csrf");
            // 比べ方には（MessageDigest.isEqual）を使う
            boolean matched = token != null && sent != null && MessageDigest.isEqual(
                sent.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8));
            if (!matched) {
                // 合わなければ403を返す。
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return false;
            }
        }
        return true;
    }
}
