package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EventLocationTest {

    private static final String POSTCODE = "12345";
    private static final String CITY = "City";
    private static final String STREET = "Street";
    private static final String NAME = "Name";
    private static final String COUNTRY = "Country";

    @Test
    void constructor_validParameters_success() {
        EventLocation eventLocation = new EventLocation(NAME, STREET, CITY, POSTCODE, COUNTRY);

        assertEquals(NAME, eventLocation.getName());
        assertEquals(STREET, eventLocation.getStreet());
        assertEquals(CITY, eventLocation.getCity());
        assertEquals(POSTCODE, eventLocation.getPostcode());
        assertEquals(COUNTRY, eventLocation.getCountry());
    }
}
