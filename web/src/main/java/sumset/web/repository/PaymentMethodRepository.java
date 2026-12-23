package sumset.web.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import sumset.web.entity.PaymentMethod;

public interface PaymentMethodRepository extends JpaRepository<PaymentMethod, Long> {

    // IDの順に返す。削除されたものは除く。
    List<PaymentMethod> findByDeletedFalseOrderByPaymentMethodId();
}
