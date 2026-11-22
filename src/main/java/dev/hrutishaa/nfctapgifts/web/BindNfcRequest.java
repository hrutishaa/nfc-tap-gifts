package dev.hrutishaa.nfctapgifts.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BindNfcRequest(@NotBlank @Size(max = 80) String nfcUid) {}
