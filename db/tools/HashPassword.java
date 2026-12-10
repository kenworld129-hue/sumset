import java.io.Console;
import java.util.Arrays;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

// パスワードを画面で受け取り、BCrypt のハッシュを 1 行で表示する。
// 実行: java -cp 'lib/*' HashPassword.java
// 前提: lib/ に spring-security-crypto-6.5.5.jar と spring-jcl-6.2.11.jar を置く
public class HashPassword {
    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.err.println("端末から実行してください");
            System.exit(1);
        }
        char[] first = console.readPassword("パスワード: ");
        char[] second = console.readPassword("もう一度: ");
        if (first == null || first.length == 0 || !Arrays.equals(first, second)) {
            System.err.println("空か、2 回の入力が一致しません");
            System.exit(1);
        }
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        System.out.println(encoder.encode(new String(first)));
    }
}
