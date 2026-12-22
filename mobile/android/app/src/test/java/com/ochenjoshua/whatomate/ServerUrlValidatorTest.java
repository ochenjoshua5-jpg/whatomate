package com.ochenjoshua.whatomate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ServerUrlValidatorTest {
    @Test
    public void acceptsHttpsOrigin() {
        ServerUrlValidator.Result result = ServerUrlValidator.validate("https://chat.example.com");
        assertTrue(result.valid);
        assertEquals("https://chat.example.com", result.normalizedUrl);
    }

    @Test
    public void addsHttpsForAPlainHostName() {
        ServerUrlValidator.Result result = ServerUrlValidator.validate("messages.example.com");
        assertTrue(result.valid);
        assertEquals("https://messages.example.com", result.normalizedUrl);
    }

    @Test
    public void keepsSubpathAndCustomTlsPort() {
        ServerUrlValidator.Result result = ServerUrlValidator.validate("  HTTPS://Chat.Example.com:8443/wa/  ");
        assertTrue(result.valid);
        assertEquals("https://chat.example.com:8443/wa", result.normalizedUrl);
        assertEquals("https://chat.example.com:8443/wa/api/setup/status", ServerUrlValidator.setupStatusEndpoint(result.normalizedUrl));
    }

    @Test
    public void rejectsCleartextAndCredentials() {
        assertFalse(ServerUrlValidator.validate("http://chat.example.com").valid);
        assertFalse(ServerUrlValidator.validate("https://owner:secret@chat.example.com").valid);
    }

    @Test
    public void rejectsQueriesFragmentsAndTraversal() {
        assertFalse(ServerUrlValidator.validate("https://chat.example.com?next=evil").valid);
        assertFalse(ServerUrlValidator.validate("https://chat.example.com/#login").valid);
        assertFalse(ServerUrlValidator.validate("https://chat.example.com/wa/../admin").valid);
    }

    @Test
    public void rejectsMissingOrInvalidHost() {
        assertFalse(ServerUrlValidator.validate("").valid);
        assertFalse(ServerUrlValidator.validate("https:///missing-host").valid);
        assertFalse(ServerUrlValidator.validate("not an address").valid);
    }
}
