package sumset.web.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import sumset.web.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    // 収入か支出の片方を、IDの順に返す。削除されたものは除く。
    List<Category> findByIncomeAndDeletedFalseOrderByCategoryId(boolean income);
}
