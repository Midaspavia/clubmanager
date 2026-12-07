package ch.ssgn.clubmanager.backend.csv;

import com.opencsv.bean.CsvBindByName;

/**
 * Bean class representing a member for CSV import/export.
 * This class uses OpenCSV annotations to map CSV columns to Java fields.
 */
public class MemberCsvBean {

    @CsvBindByName(column = "vorname")
    private String firstName;

    @CsvBindByName(column = "nachname")
    private String lastName;

    @CsvBindByName(column = "ahv")
    private String ahv;

    @CsvBindByName(column = "lizenznummer")
    private String licenseNumber;

    @CsvBindByName(column = "geburtsdatum")
    private String birthDate;

    @CsvBindByName(column = "email")
    private String email;

    @CsvBindByName(column = "telefon")
    private String phone;

    @CsvBindByName(column = "strasse")
    private String strasse;

    @CsvBindByName(column = "land")
    private String land;

    @CsvBindByName(column = "stadt")
    private String stadt;

    @CsvBindByName(column = "postleitzahl")
    private String postleitzahl;

    @CsvBindByName(column = "eintrittsdatum")
    private String joinDate;

    @CsvBindByName(column = "geschlecht")
    private String gender;

    @CsvBindByName(column = "nationalitaet")
    private String nationalitaet;

    @CsvBindByName(column = "kommentar")
    private String kommentar;

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getAhv() {
        return ahv;
    }

    public void setAhv(String ahv) {
        this.ahv = ahv;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(String birthDate) {
        this.birthDate = birthDate;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getStrasse() {
        return strasse;
    }

    public void setStrasse(String strasse) {
        this.strasse = strasse;
    }

    public String getLand() {
        return land;
    }

    public void setLand(String land) {
        this.land = land;
    }

    public String getStadt() {
        return stadt;
    }

    public void setStadt(String stadt) {
        this.stadt = stadt;
    }

    public String getPostleitzahl() {
        return postleitzahl;
    }

    public void setPostleitzahl(String postleitzahl) {
        this.postleitzahl = postleitzahl;
    }

    public String getJoinDate() {
        return joinDate;
    }

    public void setJoinDate(String joinDate) {
        this.joinDate = joinDate;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public void setNationalitaet(String nationality) {
        this.nationalitaet = nationality;
    }

    public String getNationalitaet() {
        return nationalitaet;
    }

    public void setKommentar(String comment) {
        this.kommentar = comment;
    }

    public String getKommentar() {
        return kommentar;
    }
}
