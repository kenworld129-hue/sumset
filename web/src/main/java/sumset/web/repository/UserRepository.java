package sumset.web.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import sumset.web.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);
}
