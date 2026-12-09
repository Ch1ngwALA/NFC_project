package com.unilus.livestocktraceability.utils.nfc;

import android.content.Context;
import android.nfc.FormatException;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.Ndef;
import android.nfc.tech.NdefFormatable;

import com.unilus.livestocktraceability.data.model.NFCTagData;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class NFCManager {
    private final NfcAdapter nfcAdapter;

    public NFCManager(Context context) {
        this.nfcAdapter = NfcAdapter.getDefaultAdapter(context);
    }

    public boolean isNFCSupported() {
        return nfcAdapter != null;
    }

    public boolean isNFCEnabled() {
        return nfcAdapter != null && nfcAdapter.isEnabled();
    }

    /** Hardware UID of the tag as upper-case hex, e.g. "04A3B2C1D2E3F4". */
    public static String tagUid(Tag tag) {
        byte[] id = tag.getId();
        if (id == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : id) {
            sb.append(String.format(Locale.US, "%02X", b));
        }
        return sb.toString();
    }

    public NFCTagData readFromTag(Tag tag) throws IOException, FormatException {
        Ndef ndef = Ndef.get(tag);
        if (ndef == null) {
            throw new IOException("This tag is blank or not NDEF formatted");
        }

        ndef.connect();
        try {
            NdefMessage message = ndef.getNdefMessage();
            if (message == null || message.getRecords().length == 0) {
                throw new IOException("This tag is blank");
            }
            NFCTagData data = NFCPayload.decode(parseTextRecordPayload(message.getRecords()[0].getPayload()));
            data.setTagUid(tagUid(tag));
            return data;
        } finally {
            closeQuietly(ndef);
        }
    }

    public boolean writeToTag(Tag tag, NFCTagData data) throws IOException, FormatException {
        NdefMessage message = new NdefMessage(new NdefRecord[] { createTextRecord(NFCPayload.encode(data)) });

        Ndef ndef = Ndef.get(tag);
        if (ndef != null) {
            ndef.connect();
            try {
                if (!ndef.isWritable()) {
                    throw new IOException("Tag is read-only");
                }
                if (ndef.getMaxSize() < message.toByteArray().length) {
                    throw new IOException("Tag is too small for this data");
                }
                ndef.writeNdefMessage(message);
                return true;
            } finally {
                closeQuietly(ndef);
            }
        }

        // Factory-fresh tags are often not yet NDEF formatted.
        NdefFormatable formatable = NdefFormatable.get(tag);
        if (formatable == null) {
            throw new IOException("This tag type is not supported");
        }
        formatable.connect();
        try {
            formatable.format(message);
            return true;
        } finally {
            try {
                formatable.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static void closeQuietly(Ndef ndef) {
        try {
            ndef.close();
        } catch (IOException ignored) {
        }
    }

    private static NdefRecord createTextRecord(String text) {
        byte[] textBytes = text.getBytes(StandardCharsets.UTF_8);
        byte[] lang = "en".getBytes(StandardCharsets.US_ASCII);
        byte[] payload = new byte[1 + lang.length + textBytes.length];
        payload[0] = (byte) lang.length; // status byte: UTF-8, language-code length
        System.arraycopy(lang, 0, payload, 1, lang.length);
        System.arraycopy(textBytes, 0, payload, 1 + lang.length, textBytes.length);
        return new NdefRecord(NdefRecord.TNF_WELL_KNOWN, NdefRecord.RTD_TEXT, new byte[0], payload);
    }

    private static String parseTextRecordPayload(byte[] payload) {
        if (payload == null || payload.length == 0) {
            return "";
        }
        int status = payload[0] & 0xFF;
        int langLen = status & 0x3F;
        java.nio.charset.Charset charset = (status & 0x80) == 0 ? StandardCharsets.UTF_8 : StandardCharsets.UTF_16;
        int start = 1 + langLen;
        if (start > payload.length) {
            return "";
        }
        return new String(payload, start, payload.length - start, charset);
    }
}
