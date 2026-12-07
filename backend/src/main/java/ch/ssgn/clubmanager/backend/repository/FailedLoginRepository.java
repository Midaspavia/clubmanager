package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.FailedLogin;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FailedLoginRepository extends JpaRepository<FailedLogin, UUID> {

    /**
     * Counts the number of failed logins for a specific user account since a specific time.
     *
     * @param userAccount the user account to count failed logins for
     * @param since       the time to start counting from
     * @return the number of failed logins
     */
    long countByUserAccountAndTimestampAfter(UserAccount userAccount, Instant since);

    /**
     * Counts the number of failed logins for a specific IP address since a specific time.
     *
     * @param ipAddress the IP address to count failed logins for
     * @param since     the time to start counting from
     * @return the number of failed logins
     */
    long countByIpAddressAndTimestampAfter(String ipAddress, Instant since);

    /**
     * Deletes all failed logins older than a specific cutoff time.
     *
     * @param cutoff the cutoff time
     */
    void deleteByTimestampBefore(Instant cutoff);
}
