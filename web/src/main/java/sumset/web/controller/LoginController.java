package sumset.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import sumset.web.dto.LoginUser;
import sumset.web.service.AuthService;

@Controller
public class LoginController {

    private final AuthService authService;

    public LoginController(AuthService authService) {
        this.authService = authService;
    }

    // ログイン画面
    @GetMapping("/login")
    public String showLoginForm() {
        return "login";
    }

    // フォームの送信を受ける
    @PostMapping("/login")
    public String login(
        @RequestParam("username") String username,
        @RequestParam("password") String password,
        HttpServletRequest request,
        Model model
    ) {
        Optional<LoginUser> loginUser = authService.authenticate(
            username,
            password
        );
        if (loginUser.isEmpty()) {
            // 名前とパスワードのどちらが違うかは言わない
            model.addAttribute("error", "ユーザー名またはパスワードが違います");
            return "login";
        }
        // ログインの前後でセッションIDを変える（セッション固定攻撃への備え）
        HttpSession session = request.getSession();
        request.changeSessionId();
        session.setAttribute("loginUser", loginUser.get());
        // CSRFトークンを作って、セッションに入れる（ログインのたびに新しいもの）
        session.setAttribute("csrfToken", UUID.randomUUID().toString());
        // 画面を返さずに、ホームへリダイレクトする（再読み込みで同じPOSTがもう一度送られないように）
        return "redirect:/";
    }

    // ログアウト
    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
