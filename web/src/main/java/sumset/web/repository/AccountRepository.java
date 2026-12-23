package sumset.web.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import sumset.web.entity.Account;

public interface AccountRepository extends JpaRepository<Account, Long> {

    // IDの順に返す。削除されたものは除く。
    List<Account> findByDeletedFalseOrderByAccountId();
}
