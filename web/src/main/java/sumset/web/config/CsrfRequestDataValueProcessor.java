package sumset.web.config;

import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.RequestDataValueProcessor;

// th:actionのついたPOSTのフォームに、CSRFトークンのhiddenを自動で足す。
// Beanの名前は、spring MVCが探す名前（requestDataValueProcessor）に合わせる。
@Component("requestDataValueProcessor")
public class CsrfRequestDataValueProcessor implements RequestDataValueProcessor {

    // フォームのactionを描く時に呼ばれる。フォームのメソッドをリクエストに覚えておく。
    @Override
    public String processAction(HttpServletRequest request, String action, String httpMethod) {
        request.setAttribute("csrfFormMethod", httpMethod);
        return action;
    }

    // フォームの入力欄の値を描く時に呼ばれる。何も変えない。
    @Override
    public String processFormFieldValue(HttpServletRequest request, String name, String value, String type) {
        return value;
    }

    // フォームに足すhiddenを返す
    @Override
    public Map<String, String> getExtraHiddenFields(HttpServletRequest request) {
        // POSTでないフォームには足さない（GETのフォームに足すと、CSRFトークンがURLに出る）
        if (!"POST".equalsIgnoreCase((String) request.getAttribute("csrfFormMethod"))) {
            return Map.of();
        }
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("csrfToken") == null) {
            return Map.of();
        }
        return Map.of("_csrf", (String) session.getAttribute("csrfToken"));
    }

    // リンクなどのURLを描く時に呼ばれる。何も変えない。
    @Override
    public String processUrl(HttpServletRequest request, String url) {
        return url;
    }
}
