package dev.hrutishaa.nfctapgifts.web;

import jakarta.validation.constraints.Size;

public record OpenGiftRequest(@Size(max = 80) String passphrase) {}
