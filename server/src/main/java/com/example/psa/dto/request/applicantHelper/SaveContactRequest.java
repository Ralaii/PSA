package com.example.psa.dto.request.applicantHelper;

import com.example.psa.entity.People;
import com.example.psa.entity.PeopleAddress;
import com.example.psa.enums.AddressType;
import jakarta.validation.constraints.Size;

import java.util.stream.Stream;

import static com.example.psa.util.Text.clean;

public record SaveContactRequest(
        @Size(max = 255) String houseNum,
        @Size(max = 255) String street,
        @Size(max = 255) String subdivision,
        @Size(max = 255) String barangay,
        @Size(max = 255) String cityMunicipality,
        @Size(max = 255) String province,
        @Size(max = 255) String postalCode,
        @Size(max = 255) String email,
        @Size(max = 255) String contactNumber,
        @Size(max = 255) String altEmail,
        @Size(max = 255) String altContactNumber,
        @Size(max = 2000) String onlineReferences
) {
    public void applyTo(People p) {
        p.setEmail(clean(email));
        p.setPhoneNum(clean(contactNumber));
        p.setTelephoneNum(clean(altContactNumber));
        p.setAltEmail(clean(altEmail));
        p.setOnlineReferences(clean(onlineReferences));

        PeopleAddress a = p.getAddresses().stream()
                .filter(x -> x.getAddressType() == AddressType.PRESENT)
                .findFirst().orElse(null);
        if (a == null) {
            if (!hasAddress()) return;           // nothing typed, nothing to create
            a = new PeopleAddress();
            a.setPeople(p);
            a.setAddressType(AddressType.PRESENT);
            p.getAddresses().add(a);
        }
        a.setHouseNum(clean(houseNum));
        a.setStreet(clean(street));
        a.setSubdivision(clean(subdivision));
        a.setBarangay(clean(barangay));
        a.setCityMunicipality(clean(cityMunicipality));
        a.setProvince(clean(province));
        a.setPostalCode(clean(postalCode));
    }

    private boolean hasAddress() {
        return Stream.of(houseNum, street, subdivision, barangay, cityMunicipality, province, postalCode)
                .anyMatch(v -> clean(v) != null);
    }
}