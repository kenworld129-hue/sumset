package sumset.web.dto;

import java.io.Serializable;

// セッションに入れておく、ログインユーザーの情報。パスワードハッシュは持たない。
public record LoginUser(Long userId, String username) implements Serializable {
}
