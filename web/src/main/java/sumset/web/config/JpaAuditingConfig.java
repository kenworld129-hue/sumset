package sumset.web.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

// 作成日時と更新日時を、保存の時にspringに入れさせる（@CreatedDate・@LastModifiedDateの項目）。
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
