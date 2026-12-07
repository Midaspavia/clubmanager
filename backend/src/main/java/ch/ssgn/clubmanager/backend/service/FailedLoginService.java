package ch.ssgn.clubmanager.backend.service;

import ch.ssgn.clubmanager.backend.entity.FailedLogin;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.repository.FailedLoginRepository;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for failed login attempts.
 */
@Service
@Transactional(readOnly = true)
public class FailedLoginService {

    private static final Logger LOGGER = LoggerFactory.getLogger(FailedLoginService.class);
    public static final int LOGIN_WINDOW_30MIN = 30;
    public static final int LOGIN_WINDOW_60MIN = 60;
    public static final int LOGIN_WINDOW_180MIN = 180;
    public static final int LOGIN_WINDOW_1DAY = 24;
    public static final int LOGIN_WINDOW_30MIN_USER_MAX_FAILED = 5;
    public static final int LOGIN_WINDOW_60MIN_USER_MAX_FAILED = 7;
    public static final int LOGIN_WINDOW_180MIN_USER_MAX_FAILED = 10;
    public static final int LOGIN_WINDOW_30MIN_IP_MAX_FAILED = 7;
    public static final int LOGIN_WINDOW_60MIN_IP_MAX_FAILED = 10;
    public static final int LOGIN_WINDOW_1DAY_IP_MAX_FAILED = 20;
    private final FailedLoginRepository failedLoginRepository;

    /**
     * Constructor of FailedLoginService
     *
     * @param failedLoginRepository the repository for accessing FailedLogin entities
     */
    public FailedLoginService(FailedLoginRepository failedLoginRepository) {
        this.failedLoginRepository = failedLoginRepository;

        LOGGER.debug("FailedLoginService initialized with FailedLoginRepository={}", failedLoginRepository);
    }

    /**
     * Adds a failed login attempt to the database.
     *
     * @param userAccount the user account that attempted to log in
     * @param ipAddress   the IP address of the user's device
     */
    @Transactional
    public void addFailedLoginAttempt(UserAccount userAccount, String ipAddress) {
        LOGGER.debug("Adding failed login attempt for user {} from IP {}", userAccount, ipAddress);
        ipAddress = normalizeIpAddress(ipAddress);
        FailedLogin failedLogin = new FailedLogin(ipAddress, userAccount);
        failedLoginRepository.save(failedLogin);
    }

    /**
     * Normalizes the IP address by removing any leading zeros or dots.
     *
     * @param ipAddress the IP address to normalize
     * @return the normalized IP address
     */
    private static String normalizeIpAddress(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            throw new ApiException(ErrorCode.IP_ADDRESS_NULL);
        }
        try {
            InetAddress inetAddress = InetAddress.getByName(ipAddress.trim());
            return inetAddress.getHostAddress();
        } catch (UnknownHostException e) {
            LOGGER.warn("Failed to normalize IP address: {} with error {}", ipAddress, e.getMessage());
            return ipAddress;
        }
    }

    /**
     * Checks if the user account is locked due to too many failed login attempts.
     *
     * @param userAccount the user account to check
     * @return true if the user account is locked, false otherwise
     */
    public boolean isUserAccountLocked(UserAccount userAccount) {
        Instant now = Instant.now();

        Instant last30min = now.minus(Duration.ofMinutes(LOGIN_WINDOW_30MIN));
        Instant last60min = now.minus(Duration.ofMinutes(LOGIN_WINDOW_60MIN));
        Instant last180min = now.minus(Duration.ofMinutes(LOGIN_WINDOW_180MIN));

        long attempts30 = failedLoginRepository.countByUserAccountAndTimestampAfter(userAccount, last30min);
        long attempts60 = failedLoginRepository.countByUserAccountAndTimestampAfter(userAccount, last60min);
        long attempts180 = failedLoginRepository.countByUserAccountAndTimestampAfter(userAccount, last180min);

        return attempts30 >= LOGIN_WINDOW_30MIN_USER_MAX_FAILED
                || attempts60 >= LOGIN_WINDOW_60MIN_USER_MAX_FAILED
                || attempts180 >= LOGIN_WINDOW_180MIN_USER_MAX_FAILED;
    }

    /**
     * Checks if the IP address is locked due to too many failed login attempts.
     *
     * @param ipAddress the IP address to check
     * @return true if the IP address is locked, false otherwise
     */
    public boolean isIpAddressLocked(String ipAddress) {
        Instant now = Instant.now();

        Instant last30min = now.minus(Duration.ofMinutes(LOGIN_WINDOW_30MIN));
        Instant last60min = now.minus(Duration.ofMinutes(LOGIN_WINDOW_60MIN));
        Instant last24h = now.minus(Duration.ofHours(LOGIN_WINDOW_1DAY));

        ipAddress = normalizeIpAddress(ipAddress);

        long attempts30 = failedLoginRepository.countByIpAddressAndTimestampAfter(ipAddress, last30min);
        long attempts60 = failedLoginRepository.countByIpAddressAndTimestampAfter(ipAddress, last60min);
        long attempts24h = failedLoginRepository.countByIpAddressAndTimestampAfter(ipAddress, last24h);

        return attempts30 >= LOGIN_WINDOW_30MIN_IP_MAX_FAILED
                || attempts60 >= LOGIN_WINDOW_60MIN_IP_MAX_FAILED
                || attempts24h >= LOGIN_WINDOW_1DAY_IP_MAX_FAILED;
    }
}
