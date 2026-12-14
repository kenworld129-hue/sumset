package sumset.web.controller;

import java.time.LocalDateTime;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

// 確認用の画面。リクエスト→Controller→テンプレートの流れを見るためのもので、本物の画面ができたら消す。
@Controller
public class HelloController {

    @GetMapping("/hello")
    public String hello(Model model) {
        model.addAttribute("message", "こんにちは、sumset");
        model.addAttribute("now", LocalDateTime.now());
        // 戻り値は画面の名前。templates/hello.htmlが使われる
        return "hello";
    }
}
