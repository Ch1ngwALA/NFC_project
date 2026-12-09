package com.unilus.livestocktraceability.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.unilus.livestocktraceability.data.model.NFCTagData;
import com.unilus.livestocktraceability.utils.nfc.NFCPayload;

import org.junit.Test;

public class NFCPayloadTest {
    private static final String ID = "a1b2c3d4-5e6f-4a8b-9c0d-e1f2a3b4c5d6";

    @Test
    public void encodedPayloadIsFixedWidthAndFitsNtag213() {
        NFCTagData d = new NFCTagData(ID, "20260216", "John Musonda", "0977123456");
        String payload = NFCPayload.encode(d);
        assertEquals(NFCPayload.TOTAL_LEN, payload.length());
        // NTAG213 has 144 bytes of user memory; leave room for NDEF + TLV framing (~12 bytes)
        assertTrue(payload.length() + 12 <= 144);
    }

    @Test
    public void roundTripPreservesFields() {
        NFCTagData d = new NFCTagData(ID, "20260216", "John Musonda", "0977123456");
        NFCTagData back = NFCPayload.decode(NFCPayload.encode(d));
        assertEquals(ID, back.getAnimalId());
        assertEquals("20260216", back.getRegistrationDate());
        assertEquals("John Musonda", back.getOwnerName());
        assertEquals("0977123456", back.getOwnerContact());
    }

    @Test
    public void overlongOwnerNameIsTruncatedWithoutShiftingLaterFields() {
        String longName = "A very long owner name that goes well past thirty six characters";
        NFCTagData d = new NFCTagData(ID, "20260216", longName, "+260 977-123456");
        String payload = NFCPayload.encode(d);
        assertEquals(NFCPayload.TOTAL_LEN, payload.length());
        NFCTagData back = NFCPayload.decode(payload);
        assertEquals(ID, back.getAnimalId());
        assertEquals(longName.substring(0, 36).trim(), back.getOwnerName());
        assertEquals("260977123456", back.getOwnerContact());
    }

    @Test
    public void nullFieldsEncodeAsBlanksAndDecodeSafely() {
        NFCTagData back = NFCPayload.decode(NFCPayload.encode(new NFCTagData()));
        assertEquals("", back.getAnimalId());
        assertEquals("", back.getOwnerName());
    }

    @Test
    public void shortOrNullPayloadDoesNotThrow() {
        assertEquals("abc", NFCPayload.decode("abc").getAnimalId());
        assertEquals("", NFCPayload.decode("abc").getOwnerName());
        assertEquals("", NFCPayload.decode(null).getAnimalId() == null ? "" : NFCPayload.decode(null).getAnimalId());
    }
}
