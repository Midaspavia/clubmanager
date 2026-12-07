package ch.ssgn.clubmanager.backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

@SpringBootTest
class JWTConfigTest {

    @Autowired
    private JwtEncoder encoder;

    @Autowired
    private JwtDecoder decoder;

    @Test
    void jwtEncoder_not_null() {
        assertNotNull(encoder);
    }

    @Test
    void jwtDecoder_not_null() {
        assertNotNull(decoder);
    }

    @Test
    void encoder_and_decoder_match() {
        JwtClaimsSet claims = JwtClaimsSet.builder().subject("Testclaim").build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String encoded =
                encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        assertNotNull(encoded);
        Jwt decoded = decoder.decode(encoded);
        assertEquals("Testclaim", decoded.getSubject());
    }
}
