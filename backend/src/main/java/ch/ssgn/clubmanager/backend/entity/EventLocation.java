package ch.ssgn.clubmanager.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Size;

/**
 * Represents a location for an event.
 */
@Embeddable
public class EventLocation {
    @Size(max = 255, message = "Location name must not exceed 255 characters")
    @Column(name = "location_name")
    private String name;

    @Size(max = 255, message = "Street must not exceed 255 characters")
    @Column(name = "location_street")
    private String street;

    @Size(max = 255, message = "City must not exceed 255 characters")
    @Column(name = "location_city")
    private String city;

    @Size(max = 20, message = "Postcode must not exceed 20 characters")
    @Column(name = "location_postcode", length = 20)
    private String postcode;

    @Size(max = 255, message = "Country must not exceed 255 characters")
    @Column(name = "location_country")
    private String country;

    public EventLocation() {}

    public EventLocation(String name, String street, String city, String postcode, String country) {
        setName(name);
        setStreet(street);
        setCity(city);
        setPostcode(postcode);
        setCountry(country);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStreet() {
        return street;
    }

    public void setStreet(String street) {
        this.street = street;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPostcode() {
        return postcode;
    }

    public void setPostcode(String postcode) {
        this.postcode = postcode;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }
}
