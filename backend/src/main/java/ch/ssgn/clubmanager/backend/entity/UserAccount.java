package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

@Entity
@Table(name = "user_account")
public class UserAccount {

    @Id
    private UUID id;

    @Email(message = "Invalid email format")
    @NotBlank(message = "Email must not be empty")
    @Column(unique = true, nullable = false)
    private String email;

    private String password;

    @Enumerated(EnumType.STRING)
    private Role role;

    public UserAccount() {}

    /**
     * Constructor to create a new user account.
     * @param email The Email of the user.
     */
    public UserAccount(String email) {
        setEmail(email);
        role = Role.MEMBER;
    }

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    /**
     * Sets the email address for the user account.
     *
     * @param email the email address to be set; must not be blank and must conform to a valid email format
     */
    public void setEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ApiException(ErrorCode.EMAIL_NULL);
        }
        this.email = email;
    }

    /**
     * Gets the email address of the user account.
     *
     * @return the email address of the user account
     */
    public String getEmail() {
        return email;
    }

    /**
     * Retrieves the unique identifier of the user account.
     *
     * @return the UUID representing the unique identifier of the user account
     */
    public UUID getId() {
        return id;
    }

    /**
     * Sets the unique identifier for the user account. needed for testing purposes
     *
     * @param id the UUID to be set as the unique identifier of the user account; must not be null
     */
    public void setId(UUID id) {
        if (id == null) {
            throw new ApiException(ErrorCode.UUID_NULL);
        }
        this.id = id;
    }

    /**
     * Sets the role for the user account.
     *
     * @param role the role to be set; must not be null
     */
    public void setRole(Role role) {
        if (role == null) {
            throw new ApiException(ErrorCode.ROLE_NULL);
        }
        this.role = role;
    }

    /**
     * Gets the role of the user account.
     */
    public Role getRole() {
        return role;
    }

    /**
     * Sets the passwordHash for the user account.
     * @param passwordHash the password to be set; must not be null
     */
    public void setPasswordHash(String passwordHash) {
        this.password = passwordHash;
    }

    /**
     * Gets the passwordHash of the user account.
     * @return the passwordHash of the user account
     */
    public String getPasswordHash() {
        return password;
    }
}
