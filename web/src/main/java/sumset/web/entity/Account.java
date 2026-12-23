package sumset.web.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// 口座（お金の置き場）。
@Entity
@Table(name = "accounts")
public class Account {

    // 主キー。
    @Id
    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "account_name")
    private String accountName;

    // CASH か BANK
    @Column(name = "account_type")
    private String accountType;

    @Column(name = "is_deleted")
    private boolean deleted;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    public Long getAccountId() {
        return accountId;
    }

    public String getAccountName() {
        return accountName;
    }
}
