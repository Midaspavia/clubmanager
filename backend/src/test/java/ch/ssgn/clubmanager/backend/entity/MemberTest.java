package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.*;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MemberTest {

    private Member member;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        member = new Member("firstName", "lastName", "firstName@lastName.com");
        member.setComment("Old");
    }

    /**
     * Tests that a UUID is generated when a member is persisted without an existing ID.
     */
    @Test
    void testConstructor() {
        member = new Member();
        assertNull(member.getFirstName(), "First Name should be null");
    }

    @Test
    void testGenerateIdNoUUID() {
        entityManager.persist(member);
        entityManager.flush();
        assertNotNull(member.getId(), "Member ID should not be null");
    }

    /**
     * Tests that the same UUID is maintained when a member is persisted multiple times.
     */
    @Test
    void testGenerateIdUUID() {
        entityManager.persist(member);
        entityManager.flush();
        assertNotNull(member.getId(), "Member ID should not be null");
        UUID memberID = member.getId();
        entityManager.detach(member);
        entityManager.persist(member);
        assertNotNull(member.getId(), "Member ID should not be null");
        assertEquals(memberID, member.getId(), "Member ID should be the same");
    }

    /**
     * Tests that the first name getter returns the correct value.
     */
    @Test
    void testFirstNameGetter() {
        assertEquals("firstName", member.getFirstName(), "First name should be firstName");
    }

    /**
     * Tests that setting the first name to null throws an ApiException.
     */
    @Test
    void testFirstNameSetterNull() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> member.setFirstName(null),
                "Setting first name to null should throw an exception");
        assertEquals(ErrorCode.FIRST_NAME_NULL, ex.getErrorCode());
    }

    /**
     * Tests that setting the first name to an empty string throws an ApiException.
     */
    @Test
    void testFirstNameSetterEmpty() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> member.setFirstName(""),
                "Setting first name to empty string should throw an exception");
        assertEquals(ErrorCode.FIRST_NAME_NULL, ex.getErrorCode());
    }

    /**
     * Tests that the first name can be updated successfully.
     */
    @Test
    void testFirstNameSetter() {
        member.setFirstName("newFirstName");
        assertEquals("newFirstName", member.getFirstName(), "First name should be newFirstName");
    }

    /**
     * Tests that the last name getter returns the correct value.
     */
    @Test
    void testLastNameGetter() {
        assertEquals("lastName", member.getLastName(), "Last name should be lastName");
    }

    /**
     * Tests that setting the last name to null throws an ApiException.
     */
    @Test
    void testLastNameSetterNull() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> member.setLastName(null),
                "Setting last name to null should throw an exception");
        assertEquals(ErrorCode.LAST_NAME_NULL, ex.getErrorCode());
    }

    /**
     * Tests that setting the last name to an empty string throws an ApiException.
     */
    @Test
    void testLastNameSetterEmpty() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> member.setLastName(""),
                "Setting last name to empty string should throw an exception");
        assertEquals(ErrorCode.LAST_NAME_NULL, ex.getErrorCode());
    }

    /**
     * Tests that the last name can be updated successfully.
     */
    @Test
    void testLastNameSetter() {
        member.setLastName("newLastName");
        assertEquals("newLastName", member.getLastName(), "Last name should be newLastName");
    }

    /**
     * Tests that the birth date can be set to a valid date.
     */
    @Test
    void testBirthDateSetter() {
        LocalDate date = LocalDate.now();
        member.setBirthDate(date);
        assertEquals(date, member.getBirthDate(), "Birthdate should be set to " + date);
    }

    /**
     * Tests that setting the birthdate to a future date throws an ApiException.
     */
    @Test
    void testBirthDateSetterFuture() {
        LocalDate date = LocalDate.now().plusDays(1);
        ApiException ex = assertThrows(
                ApiException.class,
                () -> member.setBirthDate(date),
                "Setting birthdate in the future should throw an exception");
        assertEquals(ErrorCode.BIRTHDATE_FUTURE, ex.getErrorCode());
    }

    /**
     * Tests that the birthdate can be deleted successfully.
     */
    @Test
    void testBirthDateDeleter() {
        member.setBirthDate(LocalDate.now());
        assertEquals(LocalDate.now(), member.getBirthDate(), "Birthdate should be set");
        member.deleteBirthDate();
        assertNull(member.getBirthDate(), "Birthdate should be deleted");
    }

    /**
     * Tests that the join date getter returns the correct value after setting it.
     */
    @Test
    void testJoinDateGetter() {
        member.setJoinDate(LocalDate.now());
        assertEquals(LocalDate.now(), member.getJoinDate(), "Join date should be set");
    }

    /**
     * Test for AHV validation.
     */
    @Test
    void testAHVSetterValid() {
        member.setAHV("756.9217.0769.85");
        assertEquals("756.9217.0769.85", member.getAHV(), "AHV should be set");
    }

    /**
     * Test for AHV validation with invalid format (missing points).
     */
    @Test
    void testAHVSetterInvalidPoints() {
        ApiException ex = assertThrows(
                ApiException.class, () -> member.setAHV("756.9217.076985"), "AHV should validate for points.");
        assertEquals(ErrorCode.AHV_INVALID, ex.getErrorCode());
    }

    /**
     * Test for AHV validation with invalid format (invalid checksum).
     */
    @Test
    void testAHVSetterInvalidChecksum() {
        ApiException ex = assertThrows(
                ApiException.class, () -> member.setAHV("756.9217.0769.81"), "AHV should validate for checksum.");
        assertEquals(ErrorCode.AHV_INVALID, ex.getErrorCode());
    }

    /**
     * Test for AHV validation with empty value.
     */
    @Test
    void testAHVSetterEmpty() {
        ApiException ex = assertThrows(ApiException.class, () -> member.setAHV(""), "AHV should be invalid");
        assertEquals(ErrorCode.AHV_EMPTY, ex.getErrorCode());
    }

    /**
     * Test for AHV validation with null value.
     */
    @Test
    void testAHVSetterNull() {
        member.setAHV(null);
        assertNull(member.getAHV(), "AHV should be null");
    }

    @Test
    void testLicenseNumberSetterValid() {
        member.setLicenseNumber("LIC-2026-001");
        assertEquals("LIC-2026-001", member.getLicenseNumber(), "License number should be set");
    }

    @Test
    void testLicenseNumberSetterNull() {
        member.setLicenseNumber(null);
        assertNull(member.getLicenseNumber(), "License number should be null");
    }

    @Test
    void testLicenseNumberSetterBlank() {
        member.setLicenseNumber("");
        assertEquals("", member.getLicenseNumber(), "Blank license number should be allowed");
    }

    /**
     * Test for email validation with a valid email address.
     */
    @Test
    void testEmailSetterValid() {
        String validMail = "test@test.com";
        member.setEmail(validMail);
        assertEquals(validMail, member.getEmail(), "Email should be set to " + validMail);
    }

    /**
     * Test for email validation with an invalid email address.
     */
    @Test
    void testEmailSetterInvalid() {
        ApiException ex = assertThrows(ApiException.class, () -> member.setEmail("test"), "Email should be invalid");
        assertEquals(ErrorCode.EMAIL_INVALID, ex.getErrorCode());
    }

    /**
     * Test for email validation with null value.
     */
    @Test
    void testEmailSetterNull() {
        ApiException ex = assertThrows(ApiException.class, () -> member.setEmail(null), "Null email should be invalid");
        assertEquals(ErrorCode.EMAIL_NULL, ex.getErrorCode());
    }

    /**
     * Test for email validation with empty string.
     */
    @Test
    void testEmailSetterEmpty() {
        ApiException ex = assertThrows(ApiException.class, () -> member.setEmail(""), "Blank email should be invalid");
        assertEquals(ErrorCode.EMAIL_NULL, ex.getErrorCode());
    }

    /**
     * Test for email normalization.
     */
    @Test
    void testEmailSetterNormalization() {
        member.setEmail(" Test@TesT.COM ");
        assertEquals("test@test.com", member.getEmail(), "Email should be normalized");
    }

    /**
     * Test for phone number validation with a valid phone number.
     */
    @Test
    void testPhoneNumberSetter() {
        member.setPhone("079 123 45 67");
        assertEquals("079 123 45 67", member.getPhone(), "Phone number should be set");
    }

    /**
     * Test for phone number validation with null value.
     */
    @Test
    void testPhoneNumberSetterNull() {
        member.setPhone(null);
        assertNull(member.getPhone(), "Phone number should be null");
    }

    /**
     * Test for phone number validation with empty string.
     */
    @Test
    void testPhoneNumberSetterEmpty() {
        ApiException ex =
                assertThrows(ApiException.class, () -> member.setPhone(""), "Empty phone number should be invalid");
        assertEquals(ErrorCode.PHONE_NUMBER_FORMAT, ex.getErrorCode());
    }

    /**
     * Test for phone number validation with invalid format (too short).
     */
    @Test
    void testPhoneNumberSetterInvalid() {
        ApiException ex = assertThrows(
                ApiException.class, () -> member.setPhone("12345"), "Invalid phone number should be rejected");
        assertEquals(ErrorCode.PHONE_NUMBER_FORMAT, ex.getErrorCode());
    }

    /**
     * Test for phone number validation with invalid format (invalid characters).
     */
    @Test
    void testPhoneNumberSetterInvalidFormat() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> member.setPhone("A791234567"),
                "Phone number with invalid format should be rejected");
        assertEquals(ErrorCode.PHONE_NUMBER_FORMAT, ex.getErrorCode());
    }

    /**
     * Tests that a valid street can be set.
     */
    @Test
    void testStreetSetterValid() {
        member.setStreet("Bahnhofstrasse 1");
        assertEquals("Bahnhofstrasse 1", member.getStreet(), "Street should be set");
    }

    /**
     * Tests that street can be set to null.
     */
    @Test
    void testStreetSetterNull() {
        member.setStreet(null);
        assertNull(member.getStreet(), "Street should be null");
    }

    /**
     * Tests that setting street to a blank string throws an ApiException.
     */
    @Test
    void testStreetSetterBlank() {
        ApiException ex = assertThrows(
                ApiException.class, () -> member.setStreet("   "), "Blank street should throw an exception");
        assertEquals(ErrorCode.STREET_EMPTY, ex.getErrorCode());
    }

    /**
     * Tests that a valid city can be set.
     */
    @Test
    void testCitySetterValid() {
        member.setCity("Zurich");
        assertEquals("Zurich", member.getCity(), "City should be set");
    }

    /**
     * Tests that city can be set to null.
     */
    @Test
    void testCitySetterNull() {
        member.setCity(null);
        assertNull(member.getCity(), "City should be null");
    }

    /**
     * Tests that setting city to a blank string throws an ApiException.
     */
    @Test
    void testCitySetterBlank() {
        ApiException ex =
                assertThrows(ApiException.class, () -> member.setCity("   "), "Blank city should throw an exception");
        assertEquals(ErrorCode.CITY_EMPTY, ex.getErrorCode());
    }

    /**
     * Tests that a valid postcode can be set.
     */
    @Test
    void testPostcodeSetterValid() {
        member.setPostcode("8001");
        assertEquals("8001", member.getPostcode(), "Postcode should be set");
    }

    /**
     * Tests that postcode can be set to null.
     */
    @Test
    void testPostcodeSetterNull() {
        member.setPostcode(null);
        assertNull(member.getPostcode(), "Postcode should be null");
    }

    /**
     * Tests that setting postcode to a blank string throws an ApiException.
     */
    @Test
    void testPostcodeSetterBlank() {
        ApiException ex = assertThrows(
                ApiException.class, () -> member.setPostcode("   "), "Blank postcode should throw an exception");
        assertEquals(ErrorCode.POSTCODE_EMPTY, ex.getErrorCode());
    }

    /**
     * Tests that a valid country can be set.
     */
    @Test
    void testCountrySetterValid() {
        member.setCountry("CHE");
        assertEquals("CHE", member.getCountry(), "Country should be set");
    }

    /**
     * Tests that an invalid country can't be set.
     */
    @Test
    void testCountrySetterInvalid() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> member.setCountry("CHX"),
                "CHX country should throw an exception as it is no valid ISO code.");
        assertEquals(ErrorCode.COUNTRY_CODE_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that country can be set to null.
     */
    @Test
    void testCountrySetterNull() {
        member.setCountry(null);
        assertNull(member.getCountry());
    }

    /**
     * Tests that setting country to a blank string throws an ApiException.
     */
    @Test
    void testCountrySetterBlank() {
        ApiException ex = assertThrows(
                ApiException.class, () -> member.setCountry("   "), "Blank country should throw an exception");
        assertEquals(ErrorCode.COUNTRY_CODE_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that a valid nationality can be set and read back via getter.
     */
    @Test
    void testNationalitySetterGetterValid() {
        member.setNationality("CHE");
        assertEquals("CHE", member.getNationality(), "Nationality should be set");
    }

    /**
     * Tests that special nationality code CHC is allowed.
     */
    @Test
    void testNationalitySetterGetterSpecialCHC() {
        member.setNationality("CHC");
        assertEquals("CHC", member.getNationality(), "Nationality should allow CHC");
    }

    /**
     * Tests that special nationality code CHB is allowed.
     */
    @Test
    void testNationalitySetterGetterSpecialCHB() {
        member.setNationality("CHB");
        assertEquals("CHB", member.getNationality(), "Nationality should allow CHB");
    }

    /**
     * Tests that nationality can be set to null.
     */
    @Test
    void testNationalitySetterNull() {
        member.setNationality(null);
        assertNull(member.getNationality(), "Nationality should be null");
    }

    /**
     * Tests that setting nationality to a blank string throws an ApiException.
     */
    @Test
    void testNationalitySetterBlank() {
        ApiException ex = assertThrows(
                ApiException.class, () -> member.setNationality("   "), "Blank nationality should throw an exception");
        assertEquals(ErrorCode.COUNTRY_CODE_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that an invalid nationality can't be set.
     */
    @Test
    void testNationalitySetterInvalid() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> member.setNationality("CHX"),
                "CHX nationality should throw an exception as it is no valid ISO code.");
        assertEquals(ErrorCode.COUNTRY_CODE_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that the gender can be set to null.
     */
    @Test
    void testGenderSetterNull() {
        member.setGender(null);
        assertNull(member.getGender(), "Null Gender should be allowed.");
    }

    /**
     * Tests that the gender cannot be set to blank string.
     */
    @Test
    void testGenderSetterBlank() {
        assertThrows(
                IllegalArgumentException.class, () -> member.setGender(""), "Blank gender should throw an exception.");
    }

    /**
     * Tests that all allowed genders work.
     */
    @ParameterizedTest
    @ValueSource(strings = {"male", "female", "other", "Male", "feMale", "OTHER"})
    void testGenderSetterValidValues(String input) {
        member.setGender(input);
        assertNotNull(member.getGender(), "Valid gender was rejected.");
    }

    /**
     * Tests that no not allowed genders work.
     */
    @ParameterizedTest
    @ValueSource(strings = {"males", "männlich", "diverse", "ape"})
    void testGenderSetterInvalidValues(String input) {
        assertThrows(IllegalArgumentException.class, () -> member.setGender(input), "Gender should not be allowed.");
    }

    @Test
    void testFormatFullName() {
        Member member2 = new Member(" Test ", " Member ", "test@member.com");
        assertEquals("Test Member", member2.formatFullName());
    }

    @Test
    void testSelfGuardian() {
        ApiException ex = assertThrows(
                ApiException.class, () -> member.setGuardian(member), "A member cannot be their own guardian.");
        assertEquals(ErrorCode.GUARDIAN_SELF_ASSIGNMENT, ex.getErrorCode());
    }

    @Test
    void testCommentNull() {
        member.setComment(null);
        assertNull(member.getComment());
    }

    @Test
    void testCommentEmpty() {
        member.setComment("");
        assertEquals("", member.getComment());
    }

    @Test
    void testCommentSetter() {
        member.setComment("Test");
        assertEquals("Test", member.getComment());
    }
}
