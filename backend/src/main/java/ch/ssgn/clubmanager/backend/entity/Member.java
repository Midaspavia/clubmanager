package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Entity
@Table(name = "member")
public class Member {

    private static final Pattern AHVRegex = Pattern.compile("756\\.\\d{4}\\.\\d{4}\\.\\d{2}");
    private static final Pattern phoneRegex = Pattern.compile("^\\+?[\\d\\s\\-().]{7,20}$");

    @Id
    private UUID id;

    @OneToOne(optional = false, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "user_account_id", referencedColumnName = "id", nullable = false, unique = true)
    private UserAccount userAccount;

    @Email(message = "Invalid email format")
    @NotBlank(message = "Email must not be empty")
    @Column(unique = true, nullable = false)
    private String email;

    @NotBlank(message = "First name must not be empty")
    @Column(nullable = false)
    private String firstName;

    @NotBlank(message = "Last name must not be empty")
    @Column(nullable = false)
    private String lastName;

    private LocalDate birthDate;

    @Column(length = 100)
    private String street;

    @Column(length = 100)
    private String city;

    @Column(length = 10)
    private String postcode;

    @Column(length = 3)
    private String country;

    @Column(length = 3)
    private String nationality;

    @Column(length = 20)
    private String phone;

    @ManyToOne
    @JoinColumn(name = "guardian_id")
    private Member guardian;

    @Column(columnDefinition = "TEXT")
    private String comment;

    private LocalDate joinDate;

    private String ahv;

    @Column(length = 100)
    private String licenseNumber;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true)
    private final Set<GroupMember> groupMemberships = new HashSet<>();

    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true)
    private final Set<EventEntry> eventEntries = new HashSet<>();

    /**
     * Default constructor for Member.
     */
    protected Member() {}

    /**
     * Constructor for Member.
     *
     * @param firstName The first name of the member
     * @param lastName  The last name of the member
     * @param email     The email of the member
     */
    public Member(String firstName, String lastName, String email) {
        setFirstName(firstName);
        setLastName(lastName);
        setEmail(email);
        this.userAccount = new UserAccount(email);
    }

    @PrePersist
    private void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    /**
     * Getter for the id of the member.
     *
     * @return The id of the member
     */
    public UUID getId() {
        return id;
    }

    /**
     * Getter for the firstName of the member.
     *
     * @return The firstName of the member
     */
    public String getFirstName() {
        return firstName;
    }

    /**
     * Setter for the firstName of the member.
     *
     * @param firstName The firstName of the member
     */
    public void setFirstName(String firstName) {
        if (firstName == null || firstName.isBlank()) {
            throw new ApiException(ErrorCode.FIRST_NAME_NULL);
        }
        this.firstName = firstName;
    }

    /**
     * Getter for the lastName of the member.
     *
     * @return The lastName of the member
     */
    public String getLastName() {
        return lastName;
    }

    /**
     * Setter for the lastName of the member.
     *
     * @param lastName The lastName of the member
     */
    public void setLastName(String lastName) {
        if (lastName == null || lastName.isBlank()) {
            throw new ApiException(ErrorCode.LAST_NAME_NULL);
        }
        this.lastName = lastName;
    }

    /**
     * Getter for the birthdate of the member.
     *
     * @return The birthdate of the member
     */
    public LocalDate getBirthDate() {
        return birthDate;
    }

    /**
     * Setter for the birthdate of the member.
     *
     * @param birthDate The birthdate of the member
     */
    public void setBirthDate(LocalDate birthDate) {
        if (birthDate != null && birthDate.isAfter(LocalDate.now())) {
            throw new ApiException(ErrorCode.BIRTHDATE_FUTURE);
        }
        this.birthDate = birthDate;
    }

    /**
     * Deletes the birthdate of the member.
     */
    public void deleteBirthDate() {
        this.birthDate = null;
    }

    /**
     * Getter for the join date of the member.
     *
     * @return The join date of the member
     */
    public LocalDate getJoinDate() {
        return joinDate;
    }

    /**
     * Setter for the join date of the member.
     *
     * @param joinDate The join date of the member
     */
    public void setJoinDate(LocalDate joinDate) {
        this.joinDate = joinDate;
    }

    /**
     * Setter for the AHV of the member.
     *
     * @param ahv The AHV of the member
     */
    public void setAHV(String ahv) {
        if (ahv == null) {
            this.ahv = null;
        } else if (ahv.isEmpty()) {
            throw new ApiException(ErrorCode.AHV_EMPTY);
        } else {
            validateAHV(ahv);
            this.ahv = ahv;
        }
    }

    /**
     * This method checks if the AHV is valid. It checks the format and the checksum.
     *
     * @param ahv The AHV to be checked
     */
    private static void validateAHV(String ahv) {
        // validates that the AHV is in the correct format
        if (!AHVRegex.matcher(ahv).matches()) {
            throw new ApiException(ErrorCode.AHV_INVALID);
        }
        String digits = ahv.replace(".", "");
        int sum = 0;
        boolean multiplyByThree = true;

        // calculates the checksum using EAN-13 algorithm
        // The individual digits are multiplied alternately by 3 and by 1, starting from right to left and beginning
        // with the penultimate digit.
        for (int i = digits.length() - 2; i >= 0; i--) {
            int digit = Character.getNumericValue(digits.charAt(i));
            sum += digit * (multiplyByThree ? 3 : 1);
            multiplyByThree = !multiplyByThree;
        }

        // The check digit then adds this sum to the next multiple of 10.
        int expectedChecksum = (10 - (sum % 10)) % 10;
        int actualChecksum = Character.getNumericValue(digits.charAt(digits.length() - 1));
        if (expectedChecksum != actualChecksum) {
            throw new ApiException(ErrorCode.AHV_INVALID);
        }
    }

    /**
     * Getter for the AHV of the member.
     *
     * @return The AHV of the member
     */
    public String getAHV() {
        return ahv;
    }

    /**
     * Getter for the license number of the member.
     *
     * @return The license number of the member
     */
    public String getLicenseNumber() {
        return licenseNumber;
    }

    /**
     * Setter for the license number of the member.
     *
     * @param licenseNumber The license number of the member
     */
    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    /**
     * Setter for the email of the member.
     */
    public void setEmail(String email) {
        if (email == null || email.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_NULL);
        }
        try {
            InternetAddress address = new InternetAddress(email);
            address.validate();
        } catch (AddressException e) {
            throw new ApiException(ErrorCode.EMAIL_INVALID);
        }
        this.email = email.trim().toLowerCase();
    }

    /**
     * Getter for the email of the member.
     *
     * @return The email of the member
     */
    public String getEmail() {
        return email;
    }

    /**
     * Getter for the street of the member.
     *
     * @return The street of the member
     */
    public String getStreet() {
        return street;
    }

    /**
     * Setter for the street of the member.
     *
     * @param street The street of the member
     */
    public void setStreet(String street) {
        if (street != null && street.isBlank()) {
            throw new ApiException(ErrorCode.STREET_EMPTY);
        }
        this.street = street;
    }

    /**
     * Getter for the city of the member.
     *
     * @return The city of the member
     */
    public String getCity() {
        return city;
    }

    /**
     * Setter for the city of the member.
     *
     * @param city The city of the member
     */
    public void setCity(String city) {
        if (city != null && city.isBlank()) {
            throw new ApiException(ErrorCode.CITY_EMPTY);
        }
        this.city = city;
    }

    /**
     * Getter for the postcode of the member.
     *
     * @return The postcode of the member
     */
    public String getPostcode() {
        return postcode;
    }

    /**
     * Setter for the postcode of the member.
     *
     * @param postcode The postcode of the member
     */
    public void setPostcode(String postcode) {
        if (postcode != null && postcode.isBlank()) {
            throw new ApiException(ErrorCode.POSTCODE_EMPTY);
        }
        this.postcode = postcode;
    }

    /**
     * Getter for the country of the member.
     *
     * @return The country of the member
     */
    public String getCountry() {
        return country;
    }

    /**
     * Setter for the country of the member.
     *
     * @param country The country of the member
     */
    public void setCountry(String country) {
        if (country != null) {
            if (country.isBlank()
                    || !Locale.getISOCountries(Locale.IsoCountryCode.PART1_ALPHA3)
                            .contains(country.toUpperCase())) {
                throw new ApiException(ErrorCode.COUNTRY_CODE_INVALID);
            }
            this.country = country;
        } else {
            this.country = null;
        }
    }

    /**
     * Getter for the nationality of the member.
     *
     * @return The nationality of the member
     */
    public String getNationality() {
        return nationality;
    }

    /**
     * Setter for the nationality of the member.
     * CHC: Swiss C Permit
     * CHB: Swiss B Permit
     *
     * @param nationality The nationality of the member
     */
    public void setNationality(String nationality) {
        if (nationality == null) {
            this.nationality = null;
            return;
        }
        String normalized = nationality.toUpperCase();
        if (!normalized.isEmpty()
                && (!normalized.equals("CHC")
                        && !normalized.equals("CHB")
                        && !Locale.getISOCountries(Locale.IsoCountryCode.PART1_ALPHA3)
                                .contains(normalized))) {
            throw new ApiException(ErrorCode.COUNTRY_CODE_INVALID);
        }
        this.nationality = normalized;
    }

    /**
     * Getter for the phone of the member.
     *
     * @return The phone of the member
     */
    public String getPhone() {
        return phone;
    }

    /**
     * Setter for the phone of the member.
     *
     * @param phone The phone of the member
     */
    public void setPhone(String phone) {
        if (phone == null) {
            this.phone = null;
            return;
        }

        if (phone.isBlank() || !phoneRegex.matcher(phone).matches()) {
            throw new ApiException(ErrorCode.PHONE_NUMBER_FORMAT);
        }

        this.phone = phone;
    }

    /**
     * Getter for the guardian of the member.
     *
     * @return The guardian of the member
     */
    public Member getGuardian() {
        return guardian;
    }

    /**
     * Setter for the guardian of the member.
     *
     * @param guardian The guardian of the member
     */
    public void setGuardian(Member guardian) {
        if (guardian == this) {
            throw new ApiException(ErrorCode.GUARDIAN_SELF_ASSIGNMENT);
        }
        this.guardian = guardian;
    }

    /**
     * Getter for the gender of the member.
     *
     * @return The gender of the member
     */
    public Gender getGender() {
        return gender;
    }

    /**
     * Setter for the gender of the member.
     *
     * @param gender A string of the new gender.
     */
    public void setGender(String gender) {
        if (gender == null) {
            this.gender = null;
            return;
        }
        this.gender = Gender.valueOf(gender.toUpperCase());
    }

    /**
     * Getter for the group memberships of the member.
     *
     * @return The list of group memberships
     */
    public List<GroupMember> getGroupMemberships() {
        return List.copyOf(groupMemberships);
    }

    /**
     * Formats the full name of a member by concatenating first name and last name, handling null values gracefully.
     *
     * @return The formatted full name.
     */
    public String formatFullName() {
        return (firstName.trim() + " " + lastName.trim());
    }

    /**
     * Sets the comment after trimming any leading or trailing whitespace.
     * If the provided comment is null, the comment is set to null.
     *
     * @param comment the comment to be set; may be null
     */
    public void setComment(String comment) {
        if (comment == null) {
            this.comment = null;
        } else {
            this.comment = comment.trim();
        }
    }

    /**
     * Retrieves a comment as a string.
     *
     * @return the comment associated with this method
     */
    public String getComment() {
        return comment;
    }

    /**
     * Get event entries linked to this member.
     * These will be removed automatically when the member is deleted (cascade delete).
     */
    public Set<EventEntry> getEventEntries() {
        return Set.copyOf(eventEntries);
    }

    /**
     * Gets the role of the member's user account.
     *
     * @return the role of the member
     */
    public Role getRole() {
        return userAccount.getRole();
    }

    /**
     * Gets the user account associated with this member.
     *
     * @return the user account
     */
    public UserAccount getUserAccount() {
        return userAccount;
    }
}
