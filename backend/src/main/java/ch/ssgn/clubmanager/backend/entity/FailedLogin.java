package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "failed_logins")
public class FailedLogin {

    @Id
    private UUID id;

    @Column(name = "ip_address")
    private String ipAddress;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_account_id")
    private UserAccount userAccount;

    @Column(nullable = false, updatable = false)
    private Instant timestamp;

    /**
     * Default constructor for FailedLogin.
     */
    public FailedLogin() {}

    /**
     * Constructor for FailedLogin.
     *
     * @param ipAddress   The IP address of the failed login.
     * @param userAccount The user account associated with the failed login.
     */
    public FailedLogin(String ipAddress, UserAccount userAccount) {
        setIpAddress(ipAddress);
        setUserAccount(userAccount);
    }

    /**
     * Pre-persist hook to set the ID and timestamp if they are not set.
     */
    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (timestamp == null) {
            timestamp = Instant.now();
        }
    }

    /**
     * Setter for the IP address of the failed login.
     *
     * @param ipAddress The IP address of the failed login.
     */
    private void setIpAddress(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            throw new ApiException(ErrorCode.IP_ADDRESS_NULL);
        }
        this.ipAddress = ipAddress;
    }

    /**
     * Getter for the user account associated with this failed login.
     *
     * @param userAccount The user account associated with this failed login.
     */
    private void setUserAccount(UserAccount userAccount) {
        this.userAccount = userAccount;
    }
}
