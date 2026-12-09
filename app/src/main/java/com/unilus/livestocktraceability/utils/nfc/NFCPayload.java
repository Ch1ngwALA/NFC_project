package com.unilus.livestocktraceability.utils.nfc;

import com.unilus.livestocktraceability.data.model.NFCTagData;

/**
 * Fixed-width text layout stored on the tag (see technical document §6.1.2):
 *
 * <pre>
 *   0-35   Animal ID          (36)
 *  36-43   Registration date  ( 8, yyyyMMdd)
 *  44-79   Owner name         (36)
 *  80-91   Owner contact      (12, digits only)
 * </pre>
 *
 * The payload is exactly 92 characters. It is deliberately NOT padded out to
 * the full 144 bytes of user memory: the NDEF text record + TLV framing adds
 * ~10 bytes, so a 144-char payload cannot fit on an NTAG213.
 */
public final class NFCPayload {
    public static final int ID_LEN = 36;
    public static final int DATE_LEN = 8;
    public static final int NAME_LEN = 36;
    public static final int CONTACT_LEN = 12;
    public static final int TOTAL_LEN = ID_LEN + DATE_LEN + NAME_LEN + CONTACT_LEN;

    private NFCPayload() {
    }

    public static String encode(NFCTagData d) {
        return fit(d.getAnimalId(), ID_LEN)
                + fit(d.getRegistrationDate(), DATE_LEN)
                + fit(d.getOwnerName(), NAME_LEN)
                + fit(digitsOnly(d.getOwnerContact()), CONTACT_LEN);
    }

    public static NFCTagData decode(String payload) {
        NFCTagData data = new NFCTagData();
        if (payload == null) {
            return data;
        }
        data.setAnimalId(slice(payload, 0, ID_LEN));
        data.setRegistrationDate(slice(payload, ID_LEN, ID_LEN + DATE_LEN));
        data.setOwnerName(slice(payload, ID_LEN + DATE_LEN, ID_LEN + DATE_LEN + NAME_LEN));
        data.setOwnerContact(slice(payload, ID_LEN + DATE_LEN + NAME_LEN, TOTAL_LEN));
        return data;
    }

    /** Strips control characters, truncates to {@code len} and right-pads with spaces. */
    static String fit(String value, int len) {
        String v = value == null ? "" : value.replaceAll("\\p{Cntrl}", " ").trim();
        if (v.length() > len) {
            v = v.substring(0, len);
        }
        StringBuilder sb = new StringBuilder(v);
        while (sb.length() < len) {
            sb.append(' ');
        }
        return sb.toString();
    }

    static String digitsOnly(String value) {
        return value == null ? "" : value.replaceAll("[^0-9]", "");
    }

    private static String slice(String s, int from, int to) {
        if (s.length() <= from) {
            return "";
        }
        return s.substring(from, Math.min(to, s.length())).trim();
    }
}
