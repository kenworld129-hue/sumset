package sumset.web.service;

import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import sumset.web.dto.LoginUser;
import sumset.web.entity.User;
import sumset.web.repository.UserRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // 合えば、ログイン中の利用者を返す。合わなければ、空のOptional
    public Optional<LoginUser> authenticate(String username, String rawPassword) {
        Optional<User> found = userRepository.findByUsername(username);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        User user = found.get();
        // 入力されたパスワードを、DBのハッシュと照らす。
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            return Optional.empty();
        }
        return Optional.of(new LoginUser(user.getUserId(), user.getUsername()));
    }
}
