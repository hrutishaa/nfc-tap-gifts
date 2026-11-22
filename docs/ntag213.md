# Programming an NTAG213

The sticker stores a link. The letter stays on the server. An NTAG213 has 144 bytes of user memory (pages 4 through 39) and NXP rates the NDEF area at 137 bytes, so a long love note will not fit on the chip and should not be written there anyway: anything on the tag can be read by any phone.

## What the phone does

A phone tap reads an NFC Forum Well Known URI record and opens it in the browser. The browser does not receive the tag UID. iOS does not expose the UID to a web page at all. Bind the UID when you want a record of which sticker you programmed, or when a native reader will call `GET /api/gifts/by-uid/{uid}`. The URL on the tag should be the short-code link:

```text
https://your-host/g/KEEPSAKE
```

Set `PUBLIC_BASE_URL` to an address the phone can reach before you create the gift. `localhost` on the phone is the phone, not the computer running the server.

## Memory, briefly

| Item | NTAG213 |
| --- | --- |
| Type | NFC Forum Type 2, ISO 14443-3A |
| UID | 7 bytes |
| User memory | 144 bytes, pages `04h`–`27h` |
| Published NDEF size | 137 bytes |
| Capability container | Usually `E1 10 12 00` from the factory |

`E1` is the NDEF magic byte, `10` is version 1.0, `12` means 144 bytes (`0x12 * 8`), and `00` means the tag is readable and writable. Format the tag in the writer app if those bytes are missing. Do not set the dynamic lock bits (page `28h`) unless you mean to make the sticker permanent.

## Sample URI record

For `https://gifts.example/g/KEEPSAKE` the app emits this NDEF message. The prefix code `0x04` means `https://`, which keeps the record shorter than storing the scheme as text.

| Bytes | Meaning |
| --- | --- |
| `D1` | Message begin, message end, short record, TNF well-known (`0x01`) |
| `01` | Type length |
| `19` | Payload length, 25 bytes |
| `55` | Type `U` |
| `04` | URI prefix `https://` |
| the rest | `gifts.example/g/KEEPSAKE` |

```text
D10119550467696674732E6578616D706C652F672F4B45455053414B45
```

Type 2 tags wrap that message in an NDEF TLV (`0x03`), a length, and a terminator (`0xFE`):

```text
031DD10119550467696674732E6578616D706C652F672F4B45455053414B45FE
```

`POST /api/gifts` returns `ndef.messageHex` and `ndef.tlvHex` for the real tap URL, plus `ndef.fitsNtag213`. Other prefixes the encoder uses:

| Code | Expands to |
| --- | --- |
| `0x01` | `http://www.` |
| `0x02` | `https://www.` |
| `0x03` | `http://` |
| `0x04` | `https://` |

A local URL such as `http://192.168.1.20:8080/g/KEEPSAKE` uses `0x03` and is still far under 137 bytes.

## NXP TagWriter

1. Create the gift and copy the tap URL from the program page.
2. Open TagWriter, choose Write tags, then New dataset, then URL / URI.
3. Paste the tap URL. Do not add a text record with the letter.
4. Write, and hold the sticker to the phone until it confirms.
5. If the write fails because the tag is not NDEF formatted, format it, then write again.
6. Read the tag, copy the UID, and bind it on the program page or with `PATCH /api/gifts/{code}/nfc-uid`.

## NFC Tools

1. Write, Add a record, URL / URI.
2. Paste the tap URL and write it to the sticker.
3. Read, then Tag information, and copy the UID if you want it stored.

## Desktop reader

With a USB reader such as an ACR122U, [nfcpy](https://github.com/nfcpy/nfcpy) and [ndeflib](https://github.com/nfcpy/ndeflib) can write the same URI record. Run this on your own machine, with your own tag on the reader:

```python
import ndef
import nfc

uri = "http://192.168.1.20:8080/g/KEEPSAKE"

def on_connect(tag):
    tag.ndef.records = [ndef.UriRecord(uri)]
    print(tag.identifier.hex())
    return True

with nfc.ContactlessFrontend("usb") as clf:
    clf.connect(rdwr={"on-connect": on_connect})
```

The bytes from `ndef.message_encoder` match `ndef.messageHex` from the API. The TLV wrapper is what a Type 2 chip stores around that message; TagWriter and NFC Tools add it for you when you choose a URL record.

## Check the tap

Lock the phone, tap the sticker, and you should land on `/g/{code}` with the seal closed. The message is not in that first response. Open it, and enter the passphrase if you set one.
